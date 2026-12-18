import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer, switchMap, of, catchError } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { ChatService } from '../../core/services/chat.service';
import { MessageResponse, ThreadSummaryResponse } from '../../core/models/chat.models';

@Component({
  selector: 'app-chat',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './chat.html',
})
export class Chat implements OnInit {
  private readonly chat = inject(ChatService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroy = inject(DestroyRef);
  protected readonly auth = inject(AuthService);
  protected readonly threads = signal<ThreadSummaryResponse[]>([]);
  protected readonly selected = signal<ThreadSummaryResponse | null>(null);
  protected readonly messages = signal<MessageResponse[]>([]);
  protected readonly error = signal('');
  protected readonly sending = signal(false);
  protected readonly loading = signal(true);
  protected readonly form = inject(FormBuilder).nonNullable.group({
    body: ['', [Validators.required, Validators.maxLength(4000)]],
  });

  ngOnInit(): void {
    this.chat.getMyThreads().pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: (threads) => {
        this.threads.set(threads);
        this.loading.set(false);
        this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroy)).subscribe((params) => {
          this.selected.set(threads.find((thread) => thread.id === Number(params.get('thread'))) ?? null);
          this.messages.set([]);
          this.form.reset();
          this.error.set('');
          const id = this.selected()?.id;
          if (id) {
            this.chat.getMessages(id).pipe(takeUntilDestroyed(this.destroy)).subscribe({
              next: (messages) => { if (this.selected()?.id === id) this.messages.set(messages); },
              error: () => this.error.set('Could not load messages. Please try again.'),
            });
          }
        });
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Could not load conversations. Please refresh the page.');
      },
    });

    timer(5000, 5000).pipe(
      switchMap(() => {
        const id = this.selected()?.id;
        return id ? this.chat.getMessages(id).pipe(catchError(() => {
          this.error.set('Could not load messages. Please try again.');
          return of(null);
        })) : of(null);
      }),
      takeUntilDestroyed(this.destroy),
    ).subscribe((messages) => {
      if (messages) this.messages.set(messages);
    });
  }

  protected otherName(thread: ThreadSummaryResponse): string {
    return thread.clientId === this.auth.currentUser()?.userId ? thread.freelancerName : thread.clientName;
  }

  protected canAssign(thread: ThreadSummaryResponse): boolean {
    return thread.clientId === this.auth.currentUser()?.userId && thread.gigStatus === 'OPEN';
  }

  protected canReopen(thread: ThreadSummaryResponse): boolean {
    const id = this.auth.currentUser()?.userId;
    return thread.gigStatus === 'IN_PROGRESS' && thread.assignedFreelancerId === thread.freelancerId
      && (id === thread.clientId || id === thread.freelancerId);
  }

  protected changeAssignment(reopen: boolean): void {
    const thread = this.selected();
    if (!thread || this.sending()) return;
    this.sending.set(true);
    this.error.set('');
    const action = reopen ? this.chat.reopen(thread.gigId, thread.id) : this.chat.assign(thread.gigId, thread.id);
    action.pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: (updated) => {
        this.threads.update((items) => items.map((item) => item.gigId === updated.gigId
          ? { ...item, gigStatus: updated.gigStatus, assignedFreelancerId: updated.assignedFreelancerId } : item));
        if (this.selected()?.id === updated.id) this.selected.set(updated);
        this.sending.set(false);
      },
      error: () => {
        this.sending.set(false);
        this.error.set('Could not update the assignment. Refresh the page and try again.');
      },
    });
  }

  protected send(): void {
    const thread = this.selected();
    const body = this.form.getRawValue().body.trim();
    if (!thread || !body || this.form.invalid || this.sending()) return;
    this.sending.set(true);
    this.error.set('');
    this.chat.sendMessage(thread.id, { body }).pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: (message) => {
        if (this.selected()?.id === thread.id) {
          this.messages.update((items) => [...items.filter((item) => item.id !== message.id), message]);
          this.form.reset();
        }
        this.sending.set(false);
      },
      error: () => {
        this.sending.set(false);
        this.error.set('Could not send your message. Please try again.');
      },
    });
  }
}
