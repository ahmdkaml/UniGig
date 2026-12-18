import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { Subscription } from 'rxjs';
import { GigService } from '../../../core/services/gig.service';
import { ApiError } from '../../../core/models/api-error.model';
import {
  ClientGigResponse,
  ClientGigStatusFilter,
  GigStatus,
} from '../../../core/models/gig.models';

@Component({
  selector: 'app-client-dashboard',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './client-dashboard.html',
})
export class ClientDashboard implements OnInit {
  private readonly gigService = inject(GigService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly fb = inject(FormBuilder);
  private inFlight?: Subscription;

  protected readonly statusOptions: { value: ClientGigStatusFilter; label: string }[] = [
    { value: 'ALL', label: 'All statuses' },
    { value: 'OPEN', label: 'Open' },
    { value: 'IN_PROGRESS', label: 'In Progress' },
    { value: 'DELIVERED', label: 'Delivered' },
    { value: 'COMPLETED', label: 'Completed' },
    { value: 'CANCELED', label: 'Cancelled' },
  ];

  protected readonly filterForm = this.fb.nonNullable.group({
    status: 'ALL' as ClientGigStatusFilter,
  });

  protected readonly gigs = signal<ClientGigResponse[]>([]);
  protected readonly currentPage = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly totalElements = signal(0);
  protected readonly isFirstPage = signal(true);
  protected readonly isLastPage = signal(true);
  protected readonly isLoading = signal(false);
  protected readonly accessDenied = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  constructor() {
    this.filterForm.controls.status.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.loadPage(0));
  }

  ngOnInit(): void {
    this.loadPage(0);
  }

  protected statusLabel(status: GigStatus): string {
    return this.statusOptions.find((o) => o.value === status)?.label ?? status;
  }

  protected isFiltered(): boolean {
    return this.filterForm.controls.status.value !== 'ALL';
  }

  protected loadPage(page = 0): void {
    this.inFlight?.unsubscribe();
    this.isLoading.set(true);
    this.accessDenied.set(false);
    this.errorMessage.set(null);

    const targetPage = Math.max(page, 0);
    this.currentPage.set(targetPage);

    this.inFlight = this.gigService
      .getMyGigs(this.filterForm.controls.status.value, targetPage)
      .subscribe({
        next: (res) => {
          this.gigs.set(res.content ?? []);
          this.totalPages.set(res.totalPages ?? 0);
          this.totalElements.set(res.totalElements ?? 0);
          this.currentPage.set(res.number ?? targetPage);
          this.isFirstPage.set(res.first ?? this.currentPage() === 0);
          this.isLastPage.set(res.last ?? true);
          this.isLoading.set(false);
        },
        error: (err: HttpErrorResponse) => {
          this.gigs.set([]);
          this.totalPages.set(0);
          this.totalElements.set(0);
          this.isLoading.set(false);
          const apiError = err.error as ApiError | undefined;

          if (err.status === 403) {
            this.accessDenied.set(true);
            this.errorMessage.set('The client dashboard is only available to Client or Both accounts.');
          } else if (err.status === 401) {
            this.errorMessage.set('Please sign in to view your gigs.');
          } else {
            this.errorMessage.set(apiError?.message || 'Failed to load your gigs.');
          }
        },
      });
  }

  protected goToPreviousPage(): void {
    if (!this.isFirstPage() && this.currentPage() > 0) {
      this.loadPage(this.currentPage() - 1);
    }
  }

  protected goToNextPage(): void {
    if (!this.isLastPage()) {
      this.loadPage(this.currentPage() + 1);
    }
  }
}
