import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { DeliveryService } from '../../core/services/delivery.service';
import { DeliveryResponse } from '../../core/models/delivery.models';
import { ApiError } from '../../core/models/api-error.model';
import { HttpErrorResponse } from '@angular/common/http';

@Component({
  selector: 'app-delivery',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './delivery.html',
})
export class Delivery {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly service = inject(DeliveryService);
  protected readonly id = Number(this.route.snapshot.paramMap.get('id'));
  protected readonly reviewing = this.route.snapshot.queryParamMap.get('mode') === 'review';
  protected readonly previous = signal<DeliveryResponse | null>(null);
  protected readonly file = signal<File | null>(null);
  protected readonly error = signal('');
  protected readonly busy = signal(false);
  protected readonly form = inject(FormBuilder).nonNullable.group({
    note: ['', [Validators.maxLength(4000)]],
    link: ['', [Validators.maxLength(2048)]],
  });

  constructor() {
    this.service.get(this.id).subscribe({
      next: (delivery) => this.previous.set(delivery),
      error: (err: HttpErrorResponse) => {
        if (this.reviewing || err.status !== 404) this.error.set('Could not load delivery.');
      },
    });
  }

  protected selectFile(event: Event): void {
    this.file.set((event.target as HTMLInputElement).files?.[0] ?? null);
  }

  protected deliver(): void {
    const { note, link } = this.form.getRawValue();
    if (this.busy()) return;
    if (!note.trim() || (!link.trim() && !this.file()) || (this.file()?.size ?? 0) > 5 * 1024 * 1024) {
      this.error.set('Add a note and a link or file (up to 5 MB).');
      return;
    }
    const data = new FormData();
    data.append('note', note.trim());
    if (link.trim()) data.append('link', link.trim());
    const file = this.file();
    if (file) data.append('file', file);
    this.busy.set(true);
    this.service.deliver(this.id, data).subscribe({
      next: () => this.router.navigate(['/dashboard/my-work']),
      error: (err: HttpErrorResponse) => this.failed(err),
    });
  }

  protected review(accepted: boolean): void {
    const note = this.form.getRawValue().note.trim();
    if (this.busy()) return;
    if (!accepted && !note) {
      this.error.set('Add a note when requesting changes.');
      return;
    }
    this.busy.set(true);
    this.service.review(this.id, { accepted, note: note || null }).subscribe({
      next: () => this.router.navigate(['/marketplace']),
      error: (err: HttpErrorResponse) => this.failed(err),
    });
  }

  protected download(): void {
    this.service.file(this.id).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = this.previous()?.fileName ?? 'delivery';
        a.click();
        URL.revokeObjectURL(url);
      },
      error: () => this.error.set('Could not download the file.'),
    });
  }

  private failed(err: HttpErrorResponse): void {
    this.busy.set(false);
    this.error.set((err.error as ApiError | undefined)?.message || 'Could not update the delivery.');
  }
}
