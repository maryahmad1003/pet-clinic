import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router } from '@angular/router';

import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { Subject, of, throwError } from 'rxjs';

import { AccountService } from 'app/core/auth';
import { DashboardService, IAnimalCountResponse, IAppointmentCountResponse } from './dashboard.service';
import Home from './home';

describe('Home Component', () => {
  let comp: Home;
  let fixture: ComponentFixture<Home>;
  let mockRouter: Router;
  let dashboardService: { getAnimalCount: ReturnType<typeof vi.fn>; getTodayAppointmentCount: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    dashboardService = {
      getAnimalCount: vi.fn(() => of({ totalAnimals: 42 })),
      getTodayAppointmentCount: vi.fn(() => of({ totalAppointments: 3 })),
    };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: DashboardService, useValue: dashboardService },
        { provide: ActivatedRoute, useValue: {} },
        {
          provide: AccountService,
        },
      ],
    });
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(Home);
    comp = fixture.componentInstance;

    mockRouter = TestBed.inject(Router);
    vi.spyOn(mockRouter, 'navigate');
    const translateService = TestBed.inject(TranslateService);
    translateService.setTranslation(
      'fr',
      {
        home: {
          dashboard: {
            animals: {
              title: "Nombre total d'animaux",
              loading: "Chargement du nombre d'animaux...",
              error: "Impossible de charger le nombre d'animaux. Réessayez plus tard.",
            },
            appointments: {
              title: "Rendez-vous prévus aujourd'hui",
              loading: 'Chargement du nombre de rendez-vous...',
              error: 'Impossible de charger le nombre de rendez-vous. Réessayez plus tard.',
            },
          },
        },
      },
      true,
    );
    translateService.use('fr');
  });

  describe('login', () => {
    it('should navigate to /login on login', () => {
      // WHEN
      comp.login();

      // THEN
      expect(mockRouter.navigate).toHaveBeenCalledWith(['/login']);
    });
  });

  it('should display the count returned by the backend', () => {
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-cy="totalAnimals"]').textContent.trim()).toBe('42');
  });

  it('should display the number of appointments scheduled today', () => {
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-cy="totalAppointments"]').textContent.trim()).toBe('3');
  });

  it('should display a loading state for the appointment count', () => {
    const response = new Subject<IAppointmentCountResponse>();
    dashboardService.getTodayAppointmentCount.mockReturnValue(response);

    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('[role="status"]')[0].textContent).toContain('Chargement du nombre de rendez-vous');
    response.next({ totalAppointments: 2 });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[data-cy="totalAppointments"]').textContent.trim()).toBe('2');
  });

  it('should display an error when the appointment count request fails', () => {
    dashboardService.getTodayAppointmentCount.mockReturnValue(throwError(() => new Error('HTTP error')));

    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('[role="alert"]')[0].textContent).toContain(
      'Impossible de charger le nombre de rendez-vous',
    );
  });

  it('should display a loading state while the count is being fetched', () => {
    const response = new Subject<IAnimalCountResponse>();
    dashboardService.getAnimalCount.mockReturnValue(response);

    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[role="status"]').textContent).toContain("Chargement du nombre d'animaux");
    response.next({ totalAnimals: 7 });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[data-cy="totalAnimals"]').textContent.trim()).toBe('7');
  });

  it('should display zero when the backend reports no animals', () => {
    dashboardService.getAnimalCount.mockReturnValue(of({ totalAnimals: 0 }));

    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-cy="totalAnimals"]').textContent.trim()).toBe('0');
  });

  it('should display a translated error when the request fails', () => {
    dashboardService.getAnimalCount.mockReturnValue(throwError(() => new Error('HTTP error')));

    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain('Impossible de charger le nombre');
  });
});
