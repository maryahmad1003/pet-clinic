import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it, beforeEach, afterEach } from 'vitest';

import { GlobalSearchService } from './global-search.service';

describe('GlobalSearchService', () => {
  let service: GlobalSearchService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(GlobalSearchService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('sends the query to the global search endpoint', () => {
    let response: unknown;
    service.search('Rex et Mia').subscribe(result => (response = result));

    const request = httpMock.expectOne(
      httpRequest => httpRequest.url.endsWith('api/search') && httpRequest.params.get('query') === 'Rex et Mia',
    );
    expect(request.request.method).toBe('GET');
    request.flush({ clients: [], animaux: [], medecins: [], cliniques: [] });
    expect(response).toEqual({ clients: [], animaux: [], medecins: [], cliniques: [] });
  });
});
