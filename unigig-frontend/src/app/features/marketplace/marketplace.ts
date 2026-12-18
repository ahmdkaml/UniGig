import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { DeliveryService } from '../../core/services/delivery.service';
import { ChatService } from '../../core/services/chat.service';
import { GigService } from '../../core/services/gig.service';
import { ThreadSummaryResponse } from '../../core/models/chat.models';
import { Category, GigResponse } from '../../core/models/gig.models';

@Component({
  selector: 'app-marketplace',
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './marketplace.html',
})
export class Marketplace implements OnInit {
  private readonly router = inject(Router);
  protected readonly starting = signal<number | null>(null);
  private readonly fb = inject(FormBuilder);
  private readonly gigService = inject(GigService);
  private readonly deliveryService = inject(DeliveryService);
  protected readonly canceling = signal<number | null>(null);
  private readonly chatService = inject(ChatService);
  protected readonly authService = inject(AuthService);

  protected readonly categories = signal<Category[]>([]);
  protected readonly gigs = signal<GigResponse[]>([]);
  protected readonly currentPage = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly totalElements = signal(0);
  protected readonly isFirstPage = signal(true);
  protected readonly isLastPage = signal(true);
  protected readonly isLoading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly expandedThreadGigs = signal<number[]>([]);
  protected readonly threadsByGig = signal<Record<number, ThreadSummaryResponse[]>>({});
  protected readonly loadingThreads = signal<Record<number, boolean>>({});
  protected readonly threadErrors = signal<Record<number, string>>({});

  protected readonly filterForm = this.fb.group({
    keyword: [''],
    categoryId: [null as number | null],
  });

  ngOnInit(): void {
    this.loadCategories();
    this.loadGigs(0);
  }

  protected loadCategories(): void {
    this.gigService.getCategories().subscribe({
      next: (items) => this.categories.set(items),
      error: () => this.categories.set([]),
    });
  }

  protected loadGigs(page = 0): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);
    this.currentPage.set(page);

    const { keyword, categoryId } = this.filterForm.getRawValue();

    this.gigService
      .searchGigs({
        keyword: keyword ?? '',
        categoryId,
        page,
      })
      .subscribe({
        next: (res) => {
          this.gigs.set((res.content ?? []).filter((g) => g.status === 'OPEN'));
          this.totalPages.set(res.totalPages ?? 0);
          this.totalElements.set(res.totalElements ?? 0);
          this.currentPage.set(res.number ?? page);
          this.isFirstPage.set(res.first ?? this.currentPage() === 0);
          this.isLastPage.set(res.last ?? true);
          this.isLoading.set(false);
        },
        error: () => {
          this.gigs.set([]);
          this.errorMessage.set('Failed to load open gigs. Please try again.');
          this.isLoading.set(false);
        },
      });
  }

  protected onSearchSubmit(): void {
    this.loadGigs(0);
  }

  protected onCategoryChange(): void {
    this.loadGigs(0);
  }

  protected clearFilters(): void {
    this.filterForm.reset({ keyword: '', categoryId: null });
    this.loadGigs(0);
  }

  protected goToPreviousPage(): void {
    if (!this.isFirstPage() && this.currentPage() > 0) {
      this.loadGigs(this.currentPage() - 1);
    }
  }

  protected goToNextPage(): void {
    if (!this.isLastPage()) {
      this.loadGigs(this.currentPage() + 1);
    }
  }

  protected cancelGig(id: number): void {
    if (this.canceling() !== null || !window.confirm('Cancel this open gig?')) return;
    this.canceling.set(id);
    this.deliveryService.cancel(id).subscribe({
      next: () => { this.canceling.set(null); this.loadGigs(this.currentPage()); },
      error: () => { this.canceling.set(null); this.errorMessage.set('Could not cancel this gig.'); },
    });
  }

  protected canDiscuss(gig: GigResponse): boolean {
    const role = this.authService.currentUser()?.role;
    return !this.isOwnGig(gig) && (role === 'FREELANCER' || role === 'BOTH');
  }

  protected startConversation(id: number): void {
    if (this.starting() !== null) return;
    this.starting.set(id);
    this.chatService.startThread(id).subscribe({
      next: (thread) => {
        this.starting.set(null);
        this.router.navigate(['/chat'], { queryParams: { thread: thread.id } });
      },
      error: () => {
        this.starting.set(null);
        this.errorMessage.set('Could not start the conversation. Please try again.');
      },
    });
  }

  protected isOwnGig(gig: GigResponse): boolean {
    const user = this.authService.currentUser();
    return (user?.role === 'CLIENT' || user?.role === 'BOTH') && user.userId === gig.clientId;
  }

  protected canPostGig(): boolean {
    const role = this.authService.currentUser()?.role;
    return role === 'CLIENT' || role === 'BOTH';
  }

  protected isThreadsExpanded(gigId: number): boolean {
    return this.expandedThreadGigs().includes(gigId);
  }

  protected toggleThreads(gigId: number): void {
    if (this.isThreadsExpanded(gigId)) {
      this.expandedThreadGigs.update((ids) => ids.filter((id) => id !== gigId));
      return;
    }

    this.expandedThreadGigs.update((ids) => [...ids, gigId]);
    if (Object.prototype.hasOwnProperty.call(this.threadsByGig(), gigId) || this.loadingThreads()[gigId]) return;
    this.loadThreads(gigId);
  }

  protected retryThreads(gigId: number): void {
    this.loadThreads(gigId);
  }

  private loadThreads(gigId: number): void {
    this.loadingThreads.update((state) => ({ ...state, [gigId]: true }));
    this.threadErrors.update((state) => ({ ...state, [gigId]: '' }));
    this.chatService.getThreadsForGig(gigId).subscribe({
      next: (threads) => {
        this.threadsByGig.update((state) => ({ ...state, [gigId]: threads }));
        this.loadingThreads.update((state) => ({ ...state, [gigId]: false }));
      },
      error: () => {
        this.threadErrors.update((state) => ({
          ...state,
          [gigId]: 'Could not load conversations. Please try again.',
        }));
        this.loadingThreads.update((state) => ({ ...state, [gigId]: false }));
      },
    });
  }
}
