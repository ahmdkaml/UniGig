import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { DeliveryResponse, ReviewDeliveryRequest } from '../models/delivery.models';
import { GigResponse } from '../models/gig.models';

@Injectable({ providedIn: 'root' })
export class DeliveryService {
  private readonly http = inject(HttpClient);

  get(id: number): Observable<DeliveryResponse> {
    return this.http.get<DeliveryResponse>(`/api/gigs/${id}/delivery`);
  }

  deliver(id: number, data: FormData): Observable<DeliveryResponse> {
    return this.http.post<DeliveryResponse>(`/api/gigs/${id}/deliver`, data);
  }

  review(id: number, request: ReviewDeliveryRequest): Observable<DeliveryResponse> {
    return this.http.post<DeliveryResponse>(`/api/gigs/${id}/review`, request);
  }

  cancel(id: number): Observable<GigResponse> {
    return this.http.post<GigResponse>(`/api/gigs/${id}/cancel`, {});
  }

  file(id: number): Observable<Blob> {
    return this.http.get(`/api/gigs/${id}/delivery/file`, { responseType: 'blob' });
  }
}
