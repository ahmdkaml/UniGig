import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  Category,
  ClientGigResponse,
  ClientGigStatusFilter,
  GigRequest,
  GigResponse,
  GigSearchParams,
  MyWorkGigResponse,
  MyWorkTab,
  PageResponse,
} from '../models/gig.models';

@Injectable({ providedIn: 'root' })
export class GigService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/gigs';
  private readonly categoriesUrl = '/api/categories';

  searchGigs(params: GigSearchParams = {}): Observable<PageResponse<GigResponse>> {
    let httpParams = new HttpParams().set('page', String(params.page ?? 0));

    const trimmedKeyword = params.keyword?.trim();
    if (trimmedKeyword) {
      httpParams = httpParams.set('keyword', trimmedKeyword);
    }

    if (params.categoryId != null) {
      httpParams = httpParams.set('categoryId', String(params.categoryId));
    }

    return this.http.get<PageResponse<GigResponse>>(this.baseUrl, { params: httpParams });
  }

  postGig(payload: GigRequest): Observable<GigResponse> {
    return this.http.post<GigResponse>(this.baseUrl, payload);
  }

  getCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(this.categoriesUrl);
  }

  getMyWork(tab: MyWorkTab = 'ongoing', page = 0): Observable<PageResponse<MyWorkGigResponse>> {
    const params = new HttpParams()
      .set('tab', tab)
      .set('page', String(Math.max(page, 0)));

    return this.http.get<PageResponse<MyWorkGigResponse>>(`${this.baseUrl}/my-work`, { params });
  }

  getMyGigs(
    status: ClientGigStatusFilter = 'ALL',
    page = 0,
  ): Observable<PageResponse<ClientGigResponse>> {
    let params = new HttpParams().set('page', String(Math.max(page, 0)));

    if (status !== 'ALL') {
      params = params.set('status', status);
    }

    return this.http.get<PageResponse<ClientGigResponse>>(`${this.baseUrl}/mine`, { params });
  }
}
