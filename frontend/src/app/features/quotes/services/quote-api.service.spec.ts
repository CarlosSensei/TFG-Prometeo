import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { QuoteApiService } from './quote-api.service';
import { QuotePayload, QuoteSearch } from '../models/quote.model';

describe('QuoteApiService', () => {
  let service: QuoteApiService;
  let http: HttpTestingController;
  const payload: QuotePayload = {
    clientId: 7, status: 'DRAFT', quoteDate: '2026-12-05',
    expirationDate: '2027-01-05', notes: null,
    items: [{ inventoryItemId: 3, quantity: 2, discount: 10 }]
  };
  const filters: QuoteSearch = {
    active: true, page: 0, size: 10,
    sortBy: 'quoteDate', sortDirection: 'desc', status: 'DRAFT'
  };

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(QuoteApiService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('search posts all search criteria', () => {
    service.search(filters).subscribe();
    const request = http.expectOne('/api/quotes/search');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(filters);
    request.flush({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 10 });
  });

  it('loads one quote by ID', () => {
    service.findById(12).subscribe();
    const request = http.expectOne('/api/quotes/12');
    expect(request.request.method).toBe('GET');
    request.flush({ id: 12, status: 'DRAFT' });
  });

  it('creates quote using the supplied line items', () => {
    service.create(payload).subscribe();
    const request = http.expectOne('/api/quotes');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.items).toEqual(payload.items);
    request.flush({ id: 12, status: 'DRAFT' });
  });

  it('updates existing draft using PUT', () => {
    service.update(12, payload).subscribe();
    const request = http.expectOne('/api/quotes/12');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(payload);
    request.flush({ id: 12, status: 'DRAFT' });
  });

  it.each([
    ['send', 'send'], ['accept', 'accept'], ['reject', 'reject']
  ] as const)('%s performs PATCH on the correct lifecycle endpoint', (method, endpoint) => {
    service[method](12).subscribe();
    const request = http.expectOne(`/api/quotes/12/${endpoint}`);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({});
    request.flush({ id: 12, status: 'SENT' });
  });

  it('propagates a 409 conflict on an invalid transition', () => {
    let errorStatus: number | undefined;
    service.accept(12).subscribe({ error: error => errorStatus = error.status });
    http.expectOne('/api/quotes/12/accept')
      .flush({ message: 'Estado inválido' }, { status: 409, statusText: 'Conflict' });
    expect(errorStatus).toBe(409);
  });
});
