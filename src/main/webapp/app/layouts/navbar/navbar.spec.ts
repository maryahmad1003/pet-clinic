import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router } from '@angular/router';
import { FaIconLibrary } from '@fortawesome/angular-fontawesome';

import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { of, Subject, throwError } from 'rxjs';

import { Account, AccountService } from 'app/core/auth';
import { GlobalSearchService } from 'app/core/util/global-search.service';
import { IGlobalSearchResponse, IGlobalSearchResult } from 'app/core/util/global-search.model';
import { fontAwesomeIcons } from 'app/config/font-awesome-icons';
import { ProfileInfo } from 'app/layouts/profiles/profile-info.model';
import { ProfileService } from 'app/layouts/profiles/profile.service';
import { LoginService } from 'app/login/login.service';

import Navbar from './navbar';

describe('Navbar Component', () => {
  let comp: Navbar;
  let fixture: ComponentFixture<Navbar>;
  let accountService: AccountService;
  let profileService: ProfileService;
  let globalSearchService: { search: ReturnType<typeof vi.fn> };
  let router: Router;
  const account: Account = {
    activated: true,
    authorities: [],
    email: '',
    firstName: 'John',
    langKey: '',
    lastName: 'Doe',
    login: 'john.doe',
    imageUrl: '',
  };

  afterEach(() => vi.useRealTimers());

  beforeEach(() => {
    globalSearchService = { search: vi.fn(() => of(emptySearchResponse())) };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: GlobalSearchService, useValue: globalSearchService },
        {
          provide: ActivatedRoute,
          useValue: {},
        },
        provideHttpClientTesting(),
        LoginService,
      ],
    });
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(Navbar);
    comp = fixture.componentInstance;
    accountService = TestBed.inject(AccountService);
    profileService = TestBed.inject(ProfileService);
    router = TestBed.inject(Router);
    TestBed.inject(FaIconLibrary).addIcons(...fontAwesomeIcons);
    const translateService = TestBed.inject(TranslateService);
    translateService.setTranslation(
      'fr',
      { global: { search: { empty: 'Aucun résultat trouvé.', error: 'La recherche est momentanément indisponible.' } } },
      true,
    );
    translateService.use('fr');
  });

  it('should call profileService.getProfileInfo on init', () => {
    // GIVEN
    vi.spyOn(profileService, 'getProfileInfo').mockReturnValue(of(new ProfileInfo()));

    // WHEN
    comp.ngOnInit();

    // THEN
    expect(profileService.getProfileInfo).toHaveBeenCalled();
  });

  it('should hold current authenticated user in variable account', () => {
    // WHEN
    comp.ngOnInit();

    // THEN
    expect(comp.account()).toBeNull();

    // WHEN
    accountService.authenticate(account);

    // THEN
    expect(comp.account()).toEqual(account);

    // WHEN
    accountService.authenticate(null);

    // THEN
    expect(comp.account()).toBeNull();
  });

  it('should hold current authenticated user in variable account if user is authenticated before page load', () => {
    // GIVEN
    accountService.authenticate(account);

    // WHEN
    comp.ngOnInit();

    // THEN
    expect(comp.account()).toEqual(account);

    // WHEN
    accountService.authenticate(null);

    // THEN
    expect(comp.account()).toBeNull();
  });

  it('should display the global search field', () => {
    vi.spyOn(profileService, 'getProfileInfo').mockReturnValue(of(new ProfileInfo()));

    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.global-search input')).not.toBeNull();
  });

  it('should debounce a search and avoid calling the API for fewer than two characters', () => {
    vi.useFakeTimers();
    comp.onSearchInput('ca');
    vi.advanceTimersByTime(299);
    expect(globalSearchService.search).not.toHaveBeenCalled();
    vi.advanceTimersByTime(1);
    expect(globalSearchService.search).toHaveBeenCalledWith('ca');

    globalSearchService.search.mockClear();
    comp.onSearchInput('c');
    vi.advanceTimersByTime(300);
    expect(globalSearchService.search).not.toHaveBeenCalled();
  });

  it('should group non-empty results by category', () => {
    const response: IGlobalSearchResponse = {
      ...emptySearchResponse(),
      clients: [{ id: 1, type: 'CLIENT', label: 'Mamadou Diop', subtitle: 'Client' }],
      animaux: [{ id: 2, type: 'ANIMAL', label: 'Rex', subtitle: 'Chien' }],
    };
    globalSearchService.search.mockReturnValue(of(response));
    vi.useFakeTimers();
    comp.onSearchInput('re');
    vi.advanceTimersByTime(300);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.global-search input').getAttribute('role')).toBe('combobox');
    expect(fixture.nativeElement.querySelector('.global-search__results').getAttribute('role')).toBe('listbox');
    expect(fixture.nativeElement.querySelectorAll('.global-search__group')).toHaveLength(2);
    expect(fixture.nativeElement.querySelector('[role="option"]').tagName).toBe('DIV');
    expect(fixture.nativeElement.querySelector('[role="option"]').getAttribute('role')).toBe('option');
    expect(fixture.nativeElement.textContent).toContain('Mamadou Diop');
    expect(fixture.nativeElement.textContent).toContain('Rex');
  });

  it('should display an empty state when no results match', () => {
    globalSearchService.search.mockReturnValue(of(emptySearchResponse()));
    vi.useFakeTimers();
    comp.onSearchInput('zz');
    vi.advanceTimersByTime(300);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.global-search__status').textContent).toContain('Aucun résultat trouvé.');
  });

  it('should display an error state when the API call fails', () => {
    globalSearchService.search.mockReturnValue(throwError(() => new Error('network error')));
    vi.useFakeTimers();
    comp.onSearchInput('zz');
    vi.advanceTimersByTime(300);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain('La recherche est momentanément indisponible.');
  });

  it.each([
    ['CLIENT', '/client'],
    ['ANIMAL', '/animal'],
    ['MEDECIN', '/medecin'],
    ['CLINIQUE', '/clinique'],
  ] as const)('should navigate a %s result to its detail page', (type, path) => {
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const result: IGlobalSearchResult = { id: 22, type, label: 'Résultat', subtitle: 'Sous-titre' };
    comp.onSearchInput('re');
    comp.searchResults.set(emptySearchResponse());
    comp.searchOpen.set(true);

    comp.selectSearchResult(result);

    expect(navigate).toHaveBeenCalledWith([path, 22, 'view']);
    expect(comp.searchQuery()).toBe('');
    expect(comp.searchResults()).toBeNull();
    expect(comp.searchOpen()).toBe(false);
  });

  it('should navigate results with ArrowDown, ArrowUp and Enter', () => {
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    comp.searchQuery.set('re');
    comp.searchResults.set({
      ...emptySearchResponse(),
      clients: [
        { id: 1, type: 'CLIENT', label: 'Awa Fall', subtitle: 'Client' },
        { id: 2, type: 'CLIENT', label: 'Moussa Ba', subtitle: 'Client' },
      ],
    });
    comp.searchOpen.set(true);
    fixture.detectChanges();
    const combobox = fixture.nativeElement.querySelector('[role="combobox"]');
    const options = fixture.nativeElement.querySelectorAll('[role="option"]');

    comp.onSearchKeydown(new KeyboardEvent('keydown', { key: 'ArrowUp' }));
    expect(comp.activeSearchResultIndex()).toBe(1);
    fixture.detectChanges();
    expect(combobox.getAttribute('aria-activedescendant')).toBe(options[1].id);
    comp.onSearchKeydown(new KeyboardEvent('keydown', { key: 'ArrowDown' }));
    expect(comp.activeSearchResultIndex()).toBe(0);
    fixture.detectChanges();
    expect(combobox.getAttribute('aria-activedescendant')).toBe(options[0].id);
    comp.onSearchKeydown(new KeyboardEvent('keydown', { key: 'Enter' }));

    expect(navigate).toHaveBeenCalledWith(['/client', 1, 'view']);
  });

  it('should not navigate with Enter when no result is selected', () => {
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    comp.searchResults.set({ ...emptySearchResponse(), clients: [{ id: 1, type: 'CLIENT', label: 'Awa Fall', subtitle: 'Client' }] });

    comp.onSearchKeydown(new KeyboardEvent('keydown', { key: 'Enter' }));

    expect(comp.activeSearchResultIndex()).toBe(-1);
    expect(navigate).not.toHaveBeenCalled();
  });

  it('should ignore an older response while a newer search is pending', () => {
    vi.useFakeTimers();
    const oldResponse = new Subject<IGlobalSearchResponse>();
    const newResponse = new Subject<IGlobalSearchResponse>();
    globalSearchService.search.mockReturnValueOnce(oldResponse).mockReturnValueOnce(newResponse);

    comp.onSearchInput('ca');
    vi.advanceTimersByTime(300);
    comp.onSearchInput('cat');
    oldResponse.next({ ...emptySearchResponse(), clients: [{ id: 1, type: 'CLIENT', label: 'Old result', subtitle: 'Client' }] });
    expect(comp.searchResults()).toBeNull();
    expect(comp.searchLoading()).toBe(true);

    vi.advanceTimersByTime(300);
    newResponse.next({ ...emptySearchResponse(), animaux: [{ id: 2, type: 'ANIMAL', label: 'Chat', subtitle: 'Chat' }] });
    expect(comp.searchResults()?.animaux[0].label).toBe('Chat');
  });

  it('should keep the results closed when Escape is pressed before the response arrives', () => {
    vi.useFakeTimers();
    const delayedResponse = new Subject<IGlobalSearchResponse>();
    globalSearchService.search.mockReturnValue(delayedResponse);
    fixture.detectChanges();

    comp.onSearchInput('re');
    vi.advanceTimersByTime(300);
    expect(globalSearchService.search).toHaveBeenCalledWith('re');
    expect(comp.searchOpen()).toBe(true);

    comp.onSearchKeydown(new KeyboardEvent('keydown', { key: 'Escape' }));
    expect(comp.searchOpen()).toBe(false);

    delayedResponse.next({ ...emptySearchResponse(), animaux: [{ id: 4, type: 'ANIMAL', label: 'Rex', subtitle: 'Chien' }] });
    fixture.detectChanges();

    expect(comp.searchResults()?.animaux).toHaveLength(1);
    expect(comp.searchOpen()).toBe(false);
    expect(fixture.nativeElement.querySelector('[role="listbox"]')).toBeNull();
  });

  it('should close the dropdown with Escape and an outside click', () => {
    comp.searchQuery.set('re');
    comp.searchOpen.set(true);
    comp.onSearchKeydown(new KeyboardEvent('keydown', { key: 'Escape' }));
    expect(comp.searchOpen()).toBe(false);

    comp.searchOpen.set(true);
    fixture.detectChanges();
    document.body.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    expect(comp.searchOpen()).toBe(false);
  });
});

function emptySearchResponse(): IGlobalSearchResponse {
  return { clients: [], animaux: [], medecins: [], cliniques: [] };
}
