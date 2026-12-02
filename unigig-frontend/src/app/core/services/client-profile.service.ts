import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  ClientProfileRequest,
  ClientProfileResponse,
} from '../models/client-profile.models';

@Injectable({ providedIn: 'root' })
export class ClientProfileService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/clients/me';

  getMyProfile(): Observable<ClientProfileResponse> {
    return this.http.get<ClientProfileResponse>(this.baseUrl);
  }

  updateMyProfile(payload: ClientProfileRequest): Observable<ClientProfileResponse> {
    return this.http.put<ClientProfileResponse>(this.baseUrl, payload);
  }
}
