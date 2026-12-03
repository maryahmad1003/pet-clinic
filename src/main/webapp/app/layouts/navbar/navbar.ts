import { Component, HostListener, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';

import { FontAwesomeModule } from '@fortawesome/angular-fontawesome';
import { NgbCollapse } from '@ng-bootstrap/ng-bootstrap/collapse';
import { NgbDropdown, NgbDropdownMenu, NgbDropdownToggle } from '@ng-bootstrap/ng-bootstrap/dropdown';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { Subject, catchError, debounceTime, distinctUntilChanged, map, of, switchMap } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { environment } from 'environments/environment';

import { LANGUAGES } from 'app/config';
import { AccountService, StateStorageService } from 'app/core/auth';
import { ProfileService } from 'app/layouts/profiles/profile.service';
import { LoginService } from 'app/login/login.service';
import { GlobalSearchCategory, IGlobalSearchGroup, IGlobalSearchResponse, IGlobalSearchResult } from 'app/core/util/global-search.model';
import { GlobalSearchService } from 'app/core/util/global-search.service';
import { HasAnyAuthorityDirective } from 'app/shared/auth';
import { FindLanguageFromKeyPipe, TranslateDirective } from 'app/shared/language';

import ActiveMenuDirective from './active-menu.directive';

type GlobalSearchState = { query: string; results: IGlobalSearchResponse | null; error: boolean };

@Component({
  selector: 'jhi-navbar',
  templateUrl: './navbar.html',
  styleUrl: './navbar.scss',
  imports: [
    RouterLink,
    RouterLinkActive,
    FontAwesomeModule,
    NgbCollapse,
    NgbDropdown,
    NgbDropdownMenu,
    NgbDropdownToggle,
    HasAnyAuthorityDirective,
    ActiveMenuDirective,
    FindLanguageFromKeyPipe,
    TranslateDirective,
    TranslatePipe,
    // Search dropdown uses native semantic controls and existing Bootstrap styles.
  ],
})
export default class Navbar implements OnInit {
  readonly inProduction = signal(true);
  readonly isNavbarCollapsed = signal(true);
  readonly languages = LANGUAGES;
  readonly openAPIEnabled = signal(false);
  readonly version: string;
  readonly account = inject(AccountService).account;
  readonly searchQuery = signal('');
  readonly searchResults = signal<IGlobalSearchResponse | null>(null);
  readonly searchOpen = signal(false);
  readonly searchLoading = signal(false);
  readonly searchError = signal(false);
  readonly activeSearchResultIndex = signal(-1);
  readonly searchGroups = computed<IGlobalSearchGroup[]>(() => {
    const response = this.searchResults();
    if (!response) {
      return [];
    }
    return (['clients', 'animaux', 'medecins', 'cliniques'] as GlobalSearchCategory[])
      .map(key => ({ key, results: response[key] }))
      .filter(group => group.results.length > 0);
  });
  readonly flatSearchResults = computed(() => this.searchGroups().flatMap(group => group.results));

  private readonly loginService = inject(LoginService);
  private readonly globalSearchService = inject(GlobalSearchService);
  private readonly translateService = inject(TranslateService);
  private readonly stateStorageService = inject(StateStorageService);
  private readonly profileService = inject(ProfileService);
  private readonly router = inject(Router);
  private readonly searchInput = new Subject<string>();

  constructor() {
    const { VERSION } = environment;
    if (VERSION) {
      this.version = VERSION.toLowerCase().startsWith('v') ? VERSION : `v${VERSION}`;
    } else {
      this.version = '';
    }

    this.searchInput
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        switchMap(query => {
          if (query.length < 2) {
            return of({ query, results: null, error: false });
          }
          return this.globalSearchService.search(query).pipe(
            map(results => ({ query, results, error: false })),
            catchError(() => of({ query, results: null, error: true })),
          );
        }),
        takeUntilDestroyed(),
      )
      .subscribe((state: GlobalSearchState) => {
        if (state.query !== this.searchQuery().trim()) {
          return;
        }
        this.searchLoading.set(false);
        this.searchError.set(state.error);
        if (state.query.length < 2) {
          this.searchResults.set(null);
          this.searchOpen.set(false);
          return;
        }
        this.searchResults.set(state.results);
        this.activeSearchResultIndex.set(-1);
      });
  }

  ngOnInit(): void {
    this.profileService.getProfileInfo().subscribe(profileInfo => {
      this.inProduction.set(profileInfo.inProduction ?? true);
      this.openAPIEnabled.set(profileInfo.openAPIEnabled ?? false);
    });
  }

  changeLanguage(languageKey: string): void {
    this.stateStorageService.storeLocale(languageKey);
    this.translateService.use(languageKey);
  }

  collapseNavbar(): void {
    this.isNavbarCollapsed.set(true);
  }

  login(): void {
    this.router.navigate(['/login']);
  }

  logout(): void {
    this.collapseNavbar();
    this.loginService.logout();
    this.router.navigate(['']);
  }

  onSearchInput(value: string): void {
    const query = value.trim();
    const previousQuery = this.searchQuery().trim();
    this.searchQuery.set(value);
    if (query === previousQuery) {
      return;
    }
    this.searchError.set(false);
    this.activeSearchResultIndex.set(-1);
    if (query.length < 2) {
      this.searchResults.set(null);
      this.searchLoading.set(false);
      this.searchOpen.set(false);
    } else {
      this.searchResults.set(null);
      this.searchLoading.set(true);
      this.searchOpen.set(true);
    }
    this.searchInput.next(query);
  }

  onSearchKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      this.searchOpen.set(false);
      this.activeSearchResultIndex.set(-1);
      return;
    }
    const resultCount = this.flatSearchResults().length;
    if (event.key === 'ArrowDown' && resultCount > 0) {
      event.preventDefault();
      this.searchOpen.set(true);
      this.activeSearchResultIndex.update(index => (index + 1) % resultCount);
    } else if (event.key === 'ArrowUp' && resultCount > 0) {
      event.preventDefault();
      this.activeSearchResultIndex.update(index => (index <= 0 ? resultCount - 1 : index - 1));
    } else if (event.key === 'Enter' && this.activeSearchResultIndex() >= 0) {
      event.preventDefault();
      const result = this.flatSearchResults()[this.activeSearchResultIndex()];
      this.selectSearchResult(result);
    }
  }

  @HostListener('document:click', ['$event'])
  closeSearchOnOutsideClick(event: MouseEvent): void {
    if (!(event.target as HTMLElement | null)?.closest('.global-search')) {
      this.searchOpen.set(false);
      this.activeSearchResultIndex.set(-1);
    }
  }

  selectSearchResult(result: IGlobalSearchResult): void {
    const routeByType: Record<IGlobalSearchResult['type'], string> = {
      CLIENT: '/client',
      ANIMAL: '/animal',
      MEDECIN: '/medecin',
      CLINIQUE: '/clinique',
    };
    this.router.navigate([routeByType[result.type], result.id, 'view']);
    this.resetSearch();
    this.collapseNavbar();
  }

  resetSearch(): void {
    this.searchQuery.set('');
    this.searchResults.set(null);
    this.searchOpen.set(false);
    this.searchLoading.set(false);
    this.searchError.set(false);
    this.activeSearchResultIndex.set(-1);
    this.searchInput.next('');
  }

  searchResultIndex(result: IGlobalSearchResult): number {
    return this.flatSearchResults().indexOf(result);
  }
}
