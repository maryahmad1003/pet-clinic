import { MockInstance, afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';

import { FaIconLibrary } from '@fortawesome/angular-fontawesome';
import { faEye, faPencilAlt, faPlus, faSort, faSortDown, faSortUp, faSync, faTimes } from '@fortawesome/free-solid-svg-icons';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap/modal';
import { provideTranslateService } from '@ngx-translate/core';
import { Subject, of } from 'rxjs';

import { sampleWithRequiredData } from '../animal.test-samples';
import { AnimalService } from '../service/animal.service';

import { Animal } from './animal';

vi.useFakeTimers();

describe('Animal Management Component', () => {
  let httpMock: HttpTestingController;
  let comp: Animal;
  let fixture: ComponentFixture<Animal>;
  let service: AnimalService;
  let routerNavigateSpy: MockInstance;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: {
            data: of({
              defaultSort: 'id,asc',
            }),
            queryParamMap: of(
              convertToParamMap({
                page: '1',
                size: '1',
                sort: 'id,desc',
              }),
            ),
            snapshot: {
              queryParams: {},
              queryParamMap: convertToParamMap({
                page: '1',
                size: '1',
                sort: 'id,desc',
              }),
            },
          },
        },
      ],
    });

    fixture = TestBed.createComponent(Animal);
    comp = fixture.componentInstance;
    service = TestBed.inject(AnimalService);
    routerNavigateSpy = vi.spyOn(comp.router, 'navigate');

    const library = TestBed.inject(FaIconLibrary);
    library.addIcons(faEye, faPencilAlt, faPlus, faSort, faSortDown, faSortUp, faSync, faTimes);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    httpMock.verify();
  });

  it('should call load all on init', async () => {
    // WHEN
    TestBed.tick();
    const req = httpMock.expectOne({ method: 'GET' });
    req.flush([{ id: 27263 }], { headers: { link: '<http://localhost/api/foo?page=1&size=20>; rel="next"' } });
    await vi.runAllTimersAsync();

    // THEN
    expect(comp.isLoading()).toEqual(false);
    expect(comp.animals()[0]).toEqual(expect.objectContaining({ id: 27263 }));
  });

  it('should cancel previous requests when loading a new page', async () => {
    // WHEN
    TestBed.tick();
    const req = httpMock.expectOne({ method: 'GET' });
    await vi.runAllTimersAsync();

    comp.page.set(3);
    comp.load();
    await vi.runAllTimersAsync();
    const req2 = httpMock.expectOne({ method: 'GET' });
    req2.flush([{ id: 27263 }], { headers: { link: '<http://localhost/api/foo?page=1&size=20>; rel="next"' } });
    await vi.runAllTimersAsync();

    // THEN
    expect(req.cancelled).toBeTruthy();
    expect(comp.isLoading()).toEqual(false);
    expect(comp.animals()[0]).toEqual(expect.objectContaining({ id: 27263 }));
  });

  it('should not fail on resource error state', async () => {
    // GIVEN - first load triggers an HTTP error
    TestBed.tick();
    const errorReq = httpMock.expectOne({ method: 'GET' });
    errorReq.flush('error', { status: 500, statusText: 'Server Error' });
    await vi.runAllTimersAsync();

    // THEN - loading state was reset and list is empty
    expect(comp.isLoading()).toBe(false);
    expect(comp.animals()).toEqual([]);

    // WHEN - second load should still work
    comp.load();
    TestBed.tick();
    const successReq = httpMock.expectOne({ method: 'GET' });
    successReq.flush([{ id: 27263 }], { headers: { link: '<http://localhost/api/foo?page=1&size=20>; rel="next"' } });
    await vi.runAllTimersAsync();

    // THEN - subscription is still alive and second load succeeds
    expect(comp.animals()[0]).toEqual(expect.objectContaining({ id: 27263 }));
  });

  describe('trackId', () => {
    it('should forward to animalService', () => {
      const entity = { id: 27263 };
      vi.spyOn(service, 'getAnimalIdentifier');
      const id = comp.trackId(entity);
      expect(service.getAnimalIdentifier).toHaveBeenCalledWith(entity);
      expect(id).toBe(entity.id);
    });
  });

  it('should calculate the sort attribute for a non-id attribute', () => {
    // WHEN
    comp.navigateToWithComponentValues({ predicate: 'non-existing-column', order: 'asc' });

    // THEN
    expect(routerNavigateSpy).toHaveBeenLastCalledWith(
      expect.anything(),
      expect.objectContaining({
        queryParams: expect.objectContaining({
          sort: ['non-existing-column,asc'],
        }),
      }),
    );
  });

  it('should load a page', () => {
    // WHEN
    comp.navigateToPage(1);

    // THEN
    expect(routerNavigateSpy).toHaveBeenCalled();
  });

  it('should debounce the species filter and navigate to the first page with the current sort', async () => {
    TestBed.tick();
    httpMock.expectOne({ method: 'GET' }).flush([], { headers: { 'X-Total-Count': '0' } });
    await vi.runAllTimersAsync();

    comp.page.set(3);
    comp.sortState.set({ predicate: 'nom', order: 'asc' });
    comp.searchEspece(' Ch');
    comp.searchEspece(' Chat ');

    expect(routerNavigateSpy).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(300);

    expect(routerNavigateSpy).toHaveBeenLastCalledWith(
      expect.anything(),
      expect.objectContaining({
        queryParams: expect.objectContaining({ page: 1, sort: ['nom,asc'], espece: 'Chat' }),
      }),
    );
  });

  it('should preserve the species filter when changing page or sort', () => {
    comp.espece.set('Chat');

    comp.navigateToPage(2);
    expect(routerNavigateSpy).toHaveBeenLastCalledWith(
      expect.anything(),
      expect.objectContaining({ queryParams: expect.objectContaining({ page: 2, espece: 'Chat' }) }),
    );

    comp.navigateToWithComponentValues({ predicate: 'nom', order: 'asc' });
    expect(routerNavigateSpy).toHaveBeenLastCalledWith(
      expect.anything(),
      expect.objectContaining({ queryParams: expect.objectContaining({ page: 1, sort: ['nom,asc'], espece: 'Chat' }) }),
    );
  });

  it('should send the normalized species filter to the backend', async () => {
    TestBed.tick();
    httpMock.expectOne({ method: 'GET' }).flush([], { headers: { 'X-Total-Count': '0' } });
    await vi.runAllTimersAsync();

    comp.espece.set(' Chat ');
    comp.load();
    TestBed.tick();

    const request = httpMock.expectOne(req => req.url.endsWith('api/animals') && req.params.get('espece') === 'Chat');
    request.flush([], { headers: { 'X-Total-Count': '0' } });
  });

  it('should reset the species filter in the URL', async () => {
    TestBed.tick();
    httpMock.expectOne({ method: 'GET' }).flush([], { headers: { 'X-Total-Count': '0' } });
    await vi.runAllTimersAsync();

    const route = TestBed.inject(ActivatedRoute);
    Object.defineProperty(route, 'snapshot', {
      value: { ...route.snapshot, queryParamMap: convertToParamMap({ page: '2', sort: 'id,desc', espece: 'Chat' }) },
    });
    comp.espece.set('Chat');

    comp.resetEspece();
    await vi.advanceTimersByTimeAsync(300);

    expect(routerNavigateSpy).toHaveBeenLastCalledWith(
      expect.anything(),
      expect.objectContaining({ queryParams: expect.objectContaining({ page: 1, sort: ['id,desc'], espece: null }) }),
    );
  });

  it('should show the translated no-match message when the species filter has no results', async () => {
    fixture.detectChanges();
    TestBed.tick();
    httpMock.expectOne({ method: 'GET' }).flush([], { headers: { 'X-Total-Count': '0' } });
    await vi.runAllTimersAsync();
    comp.espece.set('Oiseau');
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('petclinicApp.animal.home.noSpeciesMatch');
  });

  it('should calculate the sort attribute for an id', () => {
    // WHEN
    TestBed.tick();
    httpMock.expectOne({ method: 'GET' });

    // THEN
    expect(service.animalsParams()).toMatchObject({ sort: ['id,desc'] });
  });

  describe('delete', () => {
    let ngbModal: NgbModal;
    let deleteModalMock: any;

    beforeEach(() => {
      deleteModalMock = { componentInstance: {}, closed: new Subject() };
      // NgbModal is not a singleton using TestBed.inject.
      // ngbModal = TestBed.inject(NgbModal);
      ngbModal = (comp as unknown as { modalService: NgbModal }).modalService;
      vi.spyOn(ngbModal, 'open').mockReturnValue(deleteModalMock);
    });

    it('on confirm should call load', () => {
      // GIVEN
      vi.spyOn(comp, 'load');

      // WHEN
      comp.delete(sampleWithRequiredData);
      deleteModalMock.closed.next('deleted');

      // THEN
      expect(ngbModal.open).toHaveBeenCalled();
      expect(comp.load).toHaveBeenCalled();
    });

    it('on dismiss should call load', () => {
      // GIVEN
      vi.spyOn(comp, 'load');

      // WHEN
      comp.delete(sampleWithRequiredData);
      deleteModalMock.closed.next();

      // THEN
      expect(ngbModal.open).toHaveBeenCalled();
      expect(comp.load).not.toHaveBeenCalled();
    });
  });
});
