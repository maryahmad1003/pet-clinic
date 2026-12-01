import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { FaIconLibrary } from '@fortawesome/angular-fontawesome';
import { faArrowLeft, faPencilAlt } from '@fortawesome/free-solid-svg-icons';
import { provideTranslateService } from '@ngx-translate/core';
import dayjs from 'dayjs/esm';
import { Subject, of, throwError } from 'rxjs';

import { IAnimal } from 'app/entities/animal/animal.model';
import { AnimalService } from 'app/entities/animal/service/animal.service';
import { ClientDetail } from './client-detail';

describe('Client Management Detail Component', () => {
  let comp: ClientDetail;
  let fixture: ComponentFixture<ClientDetail>;
  let findByClient: ReturnType<typeof vi.fn>;

  const animals: IAnimal[] = [
    { id: 11, nom: 'Milo', espece: 'Chat', dateNaissance: dayjs('2020-01-02'), poids: 4.5 },
    { id: 12, nom: 'Luna', espece: 'Chien', dateNaissance: dayjs('2021-05-06'), poids: 12 },
  ];

  beforeEach(() => {
    findByClient = vi.fn().mockReturnValue(of([]));
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: AnimalService, useValue: { findByClient } },
        provideRouter(
          [
            {
              path: '**',
              loadComponent: () => import('./client-detail').then(m => m.ClientDetail),
              resolve: { client: () => of({ id: 26282, nom: 'Dupont' }) },
            },
          ],
          withComponentInputBinding(),
        ),
      ],
    });
    const library = TestBed.inject(FaIconLibrary);
    library.addIcons(faArrowLeft);
    library.addIcons(faPencilAlt);
    fixture = TestBed.createComponent(ClientDetail);
    comp = fixture.componentInstance;
  });

  it('should load the client and its animals on init', async () => {
    findByClient.mockReturnValue(of(animals));
    const harness = await RouterTestingHarness.create();
    const instance = await harness.navigateByUrl('/', ClientDetail);

    expect(instance.client()).toEqual(expect.objectContaining({ id: 26282 }));
    expect(findByClient).toHaveBeenCalledWith(26282);
    expect(instance.animals()).toEqual(animals);
  });

  it('should display several animals and their requested details', () => {
    findByClient.mockReturnValue(of(animals));
    fixture.componentRef.setInput('client', { id: 26282, nom: 'Dupont' });
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Milo');
    expect(text).toContain('Chat');
    expect(text).toContain('2 Jan 2020');
    expect(text).toContain('4.5');
    expect(text).toContain('Luna');
    expect(text).toContain('Chien');
    expect(text).toContain('6 May 2021');
    expect(text).toContain('12');
  });

  it('should provide a link to each animal detail page', () => {
    findByClient.mockReturnValue(of(animals));
    fixture.componentRef.setInput('client', { id: 26282, nom: 'Dupont' });
    fixture.detectChanges();

    const links = fixture.nativeElement.querySelectorAll('a');
    expect(links.length).toBeGreaterThanOrEqual(2);
    expect(links[0].getAttribute('href')).toBe('/animal/11/view');
    expect(links[1].getAttribute('href')).toBe('/animal/12/view');
  });

  it('should display the translated empty state when the client has no animals', () => {
    fixture.componentRef.setInput('client', { id: 26282, nom: 'Dupont' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-cy="clientAnimalsEmpty"]')).not.toBeNull();
    expect(fixture.nativeElement.textContent).toContain('petclinicApp.client.detail.animalsEmpty');
  });

  it('should show a loading state while animals are being fetched', () => {
    const response = new Subject<IAnimal[]>();
    findByClient.mockReturnValue(response);
    fixture.componentRef.setInput('client', { id: 26282, nom: 'Dupont' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-cy="clientAnimalsLoading"]')).not.toBeNull();
    response.complete();
  });

  it('should show an error state when loading animals fails', () => {
    findByClient.mockReturnValue(throwError(() => new Error('Request failed')));
    fixture.componentRef.setInput('client', { id: 26282, nom: 'Dupont' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-cy="clientAnimalsError"]')).not.toBeNull();
    expect(fixture.nativeElement.textContent).toContain('petclinicApp.client.detail.animalsError');
  });

  it('should navigate to previous state', () => {
    vi.spyOn(globalThis.history, 'back');
    comp.previousState();
    expect(globalThis.history.back).toHaveBeenCalled();
  });
});
