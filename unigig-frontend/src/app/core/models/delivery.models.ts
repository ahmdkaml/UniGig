/** STRICT CONTRACT: BACKEND DTOs <-> FRONTEND MODELS */
export interface DeliveryResponse {
  id: number;
  gigId: number;
  note: string;
  link: string | null;
  fileName: string | null;
  reviewNote: string | null;
  createdAt: string;
}

export interface ReviewDeliveryRequest {
  accepted: boolean;
  note: string | null;
}
