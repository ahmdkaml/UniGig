import { GigStatus } from './gig.models';

/** Mirrors the backend ThreadStatus enum. */
export type ThreadStatus = 'OPEN' | 'CLOSED';

/** Mirrors the backend ThreadSummaryResponse record. */
export interface ThreadSummaryResponse {
  id: number;
  gigId: number;
  gigTitle: string;
  gigStatus: GigStatus;
  assignedFreelancerId: number | null;
  clientId: number;
  clientName: string;
  freelancerId: number;
  freelancerName: string;
  status: ThreadStatus;
  updatedAt: string;
}

export interface MessageRequest { body: string; }

export interface MessageResponse {
  id: number;
  senderId: number;
  body: string;
  createdAt: string;
}
