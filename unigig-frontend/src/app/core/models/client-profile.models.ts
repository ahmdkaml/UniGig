import { UserRole } from './auth.models';

/** Must match the corresponding client profile DTOs in the backend. */
export interface ClientProfileRequest {
  fullName: string;
}

export interface ClientProfileResponse {
  userId: number;
  fullName: string;
  email: string;
  role: UserRole;
}
