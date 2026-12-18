import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { MessageRequest, MessageResponse, ThreadSummaryResponse } from '../models/chat.models';

@Injectable({ providedIn: 'root' })
export class ChatService {
  private readonly http = inject(HttpClient);

  getThreadsForGig(gigId: number): Observable<ThreadSummaryResponse[]> {
    return this.http.get<ThreadSummaryResponse[]>(`/api/gigs/${gigId}/threads`);
  }

  getMyThreads(): Observable<ThreadSummaryResponse[]> {
    return this.http.get<ThreadSummaryResponse[]>('/api/threads');
  }

  startThread(gigId: number): Observable<ThreadSummaryResponse> {
    return this.http.post<ThreadSummaryResponse>(`/api/gigs/${gigId}/threads`, {});
  }

  getMessages(id: number): Observable<MessageResponse[]> {
    return this.http.get<MessageResponse[]>(`/api/threads/${id}/messages`);
  }

  sendMessage(id: number, request: MessageRequest): Observable<MessageResponse> {
    return this.http.post<MessageResponse>(`/api/threads/${id}/messages`, request);
  }
}
