import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ClientProfileService } from '../../core/services/client-profile.service';
import { ClientProfileResponse } from '../../core/models/client-profile.models';
import { ApiError } from '../../core/models/api-error.model';

@Component({
  selector: 'app-client-profile',
  imports: [ReactiveFormsModule],
  templateUrl: './client-profile.html',
})
export class ClientProfile implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly clientProfileService = inject(ClientProfileService);

  protected readonly profile = signal<ClientProfileResponse | null>(null);
  protected readonly isLoading = signal(true);
  protected readonly isEditing = signal(false);
  protected readonly isSaving = signal(false);
  protected readonly successMessage = signal<string | null>(null);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.maxLength(100)]],
  });

  ngOnInit(): void {
    this.loadProfile();
  }

  protected enableEdit(): void {
    this.form.patchValue({ fullName: this.profile()?.fullName ?? '' });
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.isEditing.set(true);
  }

  protected cancelEdit(): void {
    this.isEditing.set(false);
    this.errorMessage.set(null);
  }

  protected onSubmit(): void {
    if (this.form.invalid || this.isSaving()) return;

    this.isSaving.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.clientProfileService
      .updateMyProfile({ fullName: this.form.controls.fullName.value.trim() })
      .subscribe({
        next: (profile) => {
          this.profile.set(profile);
          this.isSaving.set(false);
          this.isEditing.set(false);
          this.successMessage.set('Your profile was saved.');
        },
        error: (error: HttpErrorResponse) => {
          this.isSaving.set(false);
          const apiError = error.error as ApiError | undefined;
          this.errorMessage.set(
            error.status === 403
              ? 'Only client accounts can update this profile.'
              : apiError?.message || 'Could not save your profile. Please try again.'
          );
        },
      });
  }

  private loadProfile(): void {
    this.clientProfileService.getMyProfile().subscribe({
      next: (profile) => {
        this.profile.set(profile);
        this.isLoading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading.set(false);
        const apiError = error.error as ApiError | undefined;
        this.errorMessage.set(
          apiError?.message || 'Could not load your profile. Please refresh and try again.'
        );
      },
    });
  }
}
