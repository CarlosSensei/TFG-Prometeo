import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { OrderApiService } from './order-api.service';
import { OrderPayload, OrderSearch } from '../models/order.model';

describe('OrderApiService', () => {
  let service: OrderApiService;
  let http: HttpTestingController;
  const payload: OrderPayload = {
    clientId: 7, orderDate: '2026-12-05', expectedDeliveryDate: null,
    notes: null, items: [{ inventoryItemId: 3, quantity: 1, discount: 0 }]
  };
  const filters: OrderSearch = {
    active: true, page: 0, size: 10,
    sortBy: 'orderDate', sortDirection: 'desc'
  };

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(OrderApiService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('search posts criteria to order search endpoint', () => {
    service.search(filters).subscribe();
    const request = http.expectOne('/api/orders/search');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(filters);
    request.flush({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 10 });
  });

  it('retrieves a specific order', () => {
    service.findById(42).subscribe();
    const request = http.expectOne('/api/orders/42');
    expect(request.request.method).toBe('GET');
    request.flush({ id: 42, status: 'PENDING' });
  });

  it('creates an order using POST', () => {
    service.create(payload).subscribe();
    const request = http.expectOne('/api/orders');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush({ id: 42, status: 'PENDING' });
  });

  it('updates an order using PUT', () => {
    service.update(42, payload).subscribe();
    const request = http.expectOne('/api/orders/42');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(payload);
    request.flush({ id: 42, status: 'PENDING' });
  });

  it('converts an accepted quote to an order', () => {
    let resultId: number | undefined;
    service.createFromQuote(12).subscribe(result => resultId = result.id);
    const request = http.expectOne('/api/orders/from-quote/12');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({});
    request.flush({ id: 42, quoteId: 12, status: 'PENDING' });
    expect(resultId).toBe(42);
  });

  it.each([
    ['confirm', 'confirm'],
    ['startPreparation', 'start-preparation'],
    ['markReady', 'ready'],
    ['deliver', 'deliver'],
    ['cancel', 'cancel']
  ] as const)('%s issues PATCH to the corresponding workflow route', (method, endpoint) => {
    service[method](42).subscribe();
    const request = http.expectOne(`/api/orders/42/${endpoint}`);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({});
    request.flush({ id: 42 });
  });

  it('propagates an insufficient-stock conflict', () => {
    let status: number | undefined;
    service.confirm(42).subscribe({ error: error => status = error.status });
    http.expectOne('/api/orders/42/confirm')
      .flush({ message: 'Stock insuficiente' }, { status: 409, statusText: 'Conflict' });
    expect(status).toBe(409);
  });
});
