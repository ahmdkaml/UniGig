import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { GigService } from '../../core/services/gig.service';
import { ApiError } from '../../core/models/api-error.model';
import { MyWorkGigResponse, MyWorkTab } from '../../core/models/gig.models';

@Component({
  selector: 'app-my-work',
  imports: [DatePipe, RouterLink],
  templateUrl: './my-work.html',
})
export class MyWork implements OnInit {
  private readonly gigService = inject(GigService);

  protected readonly activeTab = signal<MyWorkTab>('ongoing');
  protected readonly gigs = signal<MyWorkGigResponse[]>([]);
  protected readonly currentPage = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly totalElements = signal(0);
  protected readonly isFirstPage = signal(true);
  protected readonly isLastPage = signal(true);
  protected readonly isLoading = signal(false);
  protected readonly accessDenied = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly deliveringGigId = signal<number | null>(null);

  ngOnInit(): void {
    this.loadPage(0);
  }

  protected switchTab(tab: MyWorkTab): void {
    if (this.activeTab() === tab) {
      return;
    }
    this.activeTab.set(tab);
    this.loadPage(0);
  }

  protected loadPage(page = 0): void {
    this.isLoading.set(true);
    this.accessDenied.set(false);
    this.errorMessage.set(null);

    const targetPage = Math.max(page, 0);
    this.currentPage.set(targetPage);

    this.gigService.getMyWork(this.activeTab(), targetPage).subscribe({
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
        this.isLoading.set(false);
        const apiError = err.error as ApiError | undefined;

        if (err.status === 403) {
          this.accessDenied.set(true);
          this.errorMessage.set('My Work is only available to Freelancer or Both accounts.');
        } else if (err.status === 401) {
          this.errorMessage.set('Please sign in to view your work.');
        } else {
          this.errorMessage.set(apiError?.message || 'Failed to load your work items.');
        }
      },
    });
  }

  protected deliverWork(gigId: number): void {
    if (this.deliveringGigId() !== null) return;

    this.deliveringGigId.set(gigId);
    this.errorMessage.set(null);

    this.gigService.deliverWork(gigId).subscribe({
      next: () => {
        this.deliveringGigId.set(null);
        this.loadPage(this.currentPage());
      },
      error: (err: HttpErrorResponse) => {
        this.deliveringGigId.set(null);
        const apiError = err.error as ApiError | undefined;
        this.errorMessage.set(apiError?.message || 'Failed to deliver work.');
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
