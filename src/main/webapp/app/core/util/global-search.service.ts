import { HttpClient, HttpParams } from '@angular/common/http';
import { Service, inject } from '@angular/core';

import { Observable } from 'rxjs';

import { serverApiUrl } from 'app/config';

import { IGlobalSearchResponse } from './global-search.model';

@Service()
export class GlobalSearchService {
  private readonly http = inject(HttpClient);
  private readonly resourceUrl = `${serverApiUrl}api/search`;

  search(query: string): Observable<IGlobalSearchResponse> {
    const params = new HttpParams().set('query', query);
    return this.http.get<IGlobalSearchResponse>(this.resourceUrl, { params });
  }
}
