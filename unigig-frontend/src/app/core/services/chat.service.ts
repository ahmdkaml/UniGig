import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ThreadSummaryResponse } from '../models/chat.models';

@Injectable({ providedIn: 'root' })
export class ChatService {
  private readonly http = inject(HttpClient);
  private readonly gigsUrl = '/api/gigs';

  getThreadsForGig(gigId: number): Observable<ThreadSummaryResponse[]> {
    return this.http.get<ThreadSummaryResponse[]>(`${this.gigsUrl}/${gigId}/threads`);
  }
}
