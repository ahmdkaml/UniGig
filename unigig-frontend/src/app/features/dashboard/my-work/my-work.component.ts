import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { GigService } from '../../../core/services/gig.service';
import { MyWorkGigResponse, MyWorkTab } from '../../../core/models/gig.models';

@Component({
  selector: 'app-my-work',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './my-work.component.html',
})
export class MyWorkComponent implements OnInit {
  private readonly gigService = inject(GigService);

  activeTab: MyWorkTab = 'ongoing';
  gigs: MyWorkGigResponse[] = [];
  currentPage = 0;
  totalPages = 0;
  isFirstPage = true;
  isLastPage = true;
  loading = false;
  accessDenied = false;
  errorMessage: string | null = null;

  ngOnInit(): void {
    this.loadPage(0);
  }

  switchTab(tab: MyWorkTab): void {
    if (this.activeTab === tab) {
      return;
    }
    this.activeTab = tab;
    this.loadPage(0);
  }

  loadPage(page = 0): void {
    this.loading = true;
    this.accessDenied = false;
    this.errorMessage = null;
    this.currentPage = Math.max(page, 0);

    this.gigService.getMyWork(this.activeTab, this.currentPage).subscribe({
      next: (res) => {
        this.gigs = res.content ?? [];
        this.totalPages = res.totalPages ?? 0;
        this.currentPage = res.number ?? this.currentPage;
        this.isFirstPage = res.first ?? this.currentPage === 0;
        this.isLastPage = res.last ?? true;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.gigs = [];
        this.loading = false;
        if (err.status === 403) {
          this.accessDenied = true;
          this.errorMessage = 'My Work is only available to Freelancer or Both accounts.';
        } else if (err.status === 401) {
          this.errorMessage = 'Please sign in to view your work.';
        } else {
          this.errorMessage = 'Failed to load your work items.';
        }
      },
    });
  }

  deliverWork(gigId: number): void {
    this.gigService.deliverWork(gigId).subscribe({
      next: () => this.loadPage(this.currentPage),
      error: () => {
        this.errorMessage = 'Failed to deliver work.';
      },
    });
  }

  goToPreviousPage(): void {
    if (!this.isFirstPage && this.currentPage > 0) {
      this.loadPage(this.currentPage - 1);
    }
  }

  goToNextPage(): void {
    if (!this.isLastPage) {
      this.loadPage(this.currentPage + 1);
    }
  }
}
