/**
 * ============================================================================
 * STRICT CONTRACT: FRONTEND MODELS <-> BACKEND DTOs
 * ============================================================================
 * Every interface and type in this file MUST strictly mirror the corresponding
 * Java DTO record / enum in `unigig-backend` (`com.unigig.backend.dto` &
 * `com.unigig.backend.entity.UserRole`).
 *
 * - Field names (camelCase), nullability, and enum string literals MUST match
 *   1-to-1 with the serialized JSON contract of the backend DTOs.
 * - Do NOT invent frontend-only fields, rename properties, or alter types here
 *   without updating the corresponding backend DTO (and vice versa) in the
 *   same PR or coordinated ticket.
 * ============================================================================
 */

export type GigStatus = 'OPEN' | 'IN_PROGRESS' | 'DELIVERED' | 'COMPLETED' | 'CANCELED';

export type MyWorkTab = 'ongoing' | 'finished';

export type ClientGigStatusFilter = GigStatus | 'ALL';

export interface Category {
  id: number;
  name: string;
}

export interface GigRequest {
  title: string;
  description: string;
  categoryId: number;
}

export interface GigResponse {
  id: number;
  title: string;
  description: string;
  status: GigStatus;
  categoryId: number;
  categoryName: string;
  clientId: number;
  clientName: string;
  createdAt: string;
}

export interface GigSearchParams {
  keyword?: string;
  categoryId?: number | null;
  page?: number;
}

export interface MyWorkGigResponse {
  id: number;
  title: string;
  clientName: string | null;
  status: GigStatus;
  lastStatusChangeAt: string | null;
}

export interface ClientGigResponse {
  id: number;
  title: string;
  categoryName: string | null;
  status: GigStatus;
  assigneeName: string | null;
  createdAt: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}
