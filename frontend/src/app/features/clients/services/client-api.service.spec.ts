import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { ClientApiService, ClientTableSearch } from './client-api.service';
import { Client, ClientPayload } from '../models/client.model';

describe('ClientApiService', () => {
  let service: ClientApiService;
  let http: HttpTestingController;
  const payload: ClientPayload = {
    name: 'Ana', surname: 'García', lastSurname: null, dni: '12345678Z',
    phoneNumber: '600000000', email: 'ana@example.com', birthDate: '1990-01-01',
    address: null, city: 'Barcelona', postalCode: null, notes: null
  };
  const client: Client = { ...payload, id: 7, active: true, createdAt: '', updatedAt: '' };
  const search: ClientTableSearch = {
    fullName: 'Ana', active: true, page: 1, size: 5,
    sortBy: 'surname', sortDirection: 'desc'
  };

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(ClientApiService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('findAll sends pagination and sorting parameters', () => {
    service.findAll(2, 5, 'name,desc').subscribe();
    const request = http.expectOne(r => r.url === '/api/clients');
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('5');
    expect(request.request.params.get('sort')).toBe('name,desc');
    request.flush({ content: [], totalElements: 0 });
  });

  it('search posts criteria unchanged', () => {
    service.search(search).subscribe();
    const request = http.expectOne('/api/clients/search');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(search);
    request.flush({ content: [], totalElements: 0 });
  });

  it('findById requests the selected client', () => {
    let received: Client | undefined;
    service.findById(7).subscribe(value => received = value);
    const request = http.expectOne('/api/clients/7');
    expect(request.request.method).toBe('GET');
    request.flush(client);
    expect(received).toEqual(client);
  });

  it('create posts the client payload', () => {
    service.create(payload).subscribe();
    const request = http.expectOne('/api/clients');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush(client);
  });

  it('update puts the client payload to the correct ID', () => {
    service.update(7, payload).subscribe();
    const request = http.expectOne('/api/clients/7');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(payload);
    request.flush(client);
  });

  it('deactivate uses DELETE and accepts 204', () => {
    let completed = false;
    service.deactivate(7).subscribe({ complete: () => completed = true });
    const request = http.expectOne('/api/clients/7');
    expect(request.request.method).toBe('DELETE');
    request.flush(null, { status: 204, statusText: 'No Content' });
    expect(completed).toBe(true);
  });

  it('retrieves statistics and timeline using scoped endpoints', () => {
    service.getStats(7).subscribe();
    service.getTimeline(7).subscribe();
    const stats = http.expectOne('/api/clients/7/stats');
    const timeline = http.expectOne('/api/clients/7/timeline');
    expect(stats.request.method).toBe('GET');
    expect(timeline.request.method).toBe('GET');
    stats.flush({ quotesCount: 2, ordersCount: 1 });
    timeline.flush([]);
  });

  it('propagates backend errors to subscribers', () => {
    let errorStatus: number | undefined;
    service.findById(999).subscribe({ error: error => errorStatus = error.status });
    http.expectOne('/api/clients/999')
      .flush({ message: 'Cliente no encontrado' }, { status: 404, statusText: 'Not Found' });
    expect(errorStatus).toBe(404);
  });
});
