import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { App } from './app';

describe('App', () => {

  beforeEach(async () => {

    // Simula matchMedia para el entorno de testing.
    vi.stubGlobal(
      'matchMedia',
      vi.fn().mockImplementation((query: string): MediaQueryList => ({
        matches: false,
        media: query,
        onchange: null,
        addListener: vi.fn(),
        removeListener: vi.fn(),
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
        dispatchEvent: vi.fn()
      }))
    );

    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([])
      ]
    }).compileComponents();

  });

  afterEach(() => {
    vi.unstubAllGlobals();
    localStorage.removeItem('optiflow_appearance_v1');
  });

  it('should create the app', () => {

    const fixture = TestBed.createComponent(App);

    expect(fixture.componentInstance).toBeTruthy();

  });

  it('should render the router outlet', () => {

    const fixture = TestBed.createComponent(App);

    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;

    expect(
      compiled.querySelector('router-outlet')
    ).not.toBeNull();

  });

});
