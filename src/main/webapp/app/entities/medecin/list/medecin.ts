import { HttpHeaders } from '@angular/common/http';
import { Component, effect, inject, signal, untracked } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Data, ParamMap, Router, RouterLink } from '@angular/router';

import { FontAwesomeModule } from '@fortawesome/angular-fontawesome';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap/modal';
import { NgbPagination } from '@ng-bootstrap/ng-bootstrap/pagination';
import { combineLatest, filter, map, tap } from 'rxjs';

import { DEFAULT_SORT_DATA, ITEMS_PER_PAGE, ITEM_DELETED_EVENT, PAGE_HEADER, SORT, TOTAL_COUNT_RESPONSE_HEADER } from 'app/config';
import { IClinique } from 'app/entities/clinique/clinique.model';
import { CliniqueService } from 'app/entities/clinique/service/clinique.service';
import { Alert, AlertError } from 'app/shared/alert';
import { TranslateDirective } from 'app/shared/language';
import { ItemCount } from 'app/shared/pagination';
import { ListSearch } from 'app/shared/search/list-search';
import { SortByDirective, SortDirective, SortService, type SortState, sortStateSignal } from 'app/shared/sort';
import { MedecinDeleteDialog } from '../delete/medecin-delete-dialog';
import { IMedecin } from '../medecin.model';
import { MedecinService } from '../service/medecin.service';

@Component({
  selector: 'jhi-medecin',
  templateUrl: './medecin.html',
  imports: [
    RouterLink,
    FontAwesomeModule,
    AlertError,
    Alert,
    SortDirective,
    SortByDirective,
    TranslateDirective,
    NgbPagination,
    ItemCount,
    ListSearch,
  ],
})
export class Medecin {
  readonly medecins = signal<IMedecin[]>([]);
  readonly cliniques = signal<IClinique[]>([]);
  readonly searchTerm = signal('');
  readonly specialtyFilter = signal('');
  readonly clinicFilter = signal('');

  sortState = sortStateSignal({});

  readonly itemsPerPage = signal(ITEMS_PER_PAGE);
  readonly totalItems = signal(0);
  readonly page = signal(1);

  readonly router = inject(Router);
  protected readonly medecinService = inject(MedecinService);
  protected readonly cliniqueService = inject(CliniqueService);
  // eslint-disable-next-line @typescript-eslint/member-ordering
  readonly isLoading = this.medecinService.medecinsResource.isLoading;
  protected readonly activatedRoute = inject(ActivatedRoute);
  protected readonly activatedRouteState = toSignal(
    combineLatest([this.activatedRoute.queryParamMap, this.activatedRoute.data]).pipe(
      map(([queryParamMap, data]) => ({ queryParamMap, data })),
    ),
    { initialValue: { queryParamMap: this.activatedRoute.snapshot.queryParamMap, data: this.activatedRoute.snapshot.data } },
  );
  protected readonly sortService = inject(SortService);
  protected modalService = inject(NgbModal);

  constructor() {
    this.cliniqueService.query({ page: 0, size: 1000, sort: 'nom,asc' }).subscribe(response => this.cliniques.set(response.body ?? []));
    effect(() => {
      const headers = this.medecinService.medecinsResource.headers();
      if (headers) {
        this.fillComponentAttributesFromResponseHeader(headers);
      }
    });
    effect(() => {
      this.medecins.set(this.fillComponentAttributesFromResponseBody([...this.medecinService.medecins()]));
    });
    effect(() => {
      const activatedRouteState = this.activatedRouteState();
      untracked(() => {
        // Only watch for route changes. Other signals should be ignored.
        this.fillComponentAttributeFromRoute(activatedRouteState.queryParamMap, activatedRouteState.data);
        this.load();
      });
    });
  }

  trackId = (item: IMedecin): number => this.medecinService.getMedecinIdentifier(item);

  delete(medecin: IMedecin): void {
    const modalRef = this.modalService.open(MedecinDeleteDialog, { size: 'lg', backdrop: 'static' });
    modalRef.componentInstance.medecin = medecin;
    // unsubscribe not needed because closed completes on modal close
    modalRef.closed
      .pipe(
        filter(reason => reason === ITEM_DELETED_EVENT),
        tap(() => this.load()),
      )
      .subscribe();
  }

  load(): void {
    this.queryBackend();
  }

  search(query: string): void {
    const normalizedQuery = query.trim();
    this.searchTerm.set(normalizedQuery);
    const currentQuery = this.activatedRoute.snapshot.queryParamMap.get('q')?.trim() ?? '';
    if (normalizedQuery !== currentQuery) {
      this.handleNavigation(1, this.sortState(), normalizedQuery);
    }
  }

  updateSpecialtyFilter(event: Event): void {
    this.specialtyFilter.set((event.target as HTMLInputElement).value);
  }

  updateClinicFilter(event: Event): void {
    this.clinicFilter.set((event.target as HTMLSelectElement).value);
  }

  applyFilters(): void {
    this.handleNavigation(1, this.sortState());
  }

  clearFilters(): void {
    this.searchTerm.set('');
    this.specialtyFilter.set('');
    this.clinicFilter.set('');
    this.applyFilters();
  }

  navigateToWithComponentValues(event: SortState): void {
    this.handleNavigation(this.page(), event);
  }

  navigateToPage(page: number): void {
    this.handleNavigation(page, this.sortState());
  }

  protected fillComponentAttributeFromRoute(params: ParamMap, data: Data): void {
    const page = params.get(PAGE_HEADER);
    this.page.set(+(page ?? 1));
    this.sortState.set(this.sortService.parseSortParam(params.get(SORT) ?? data[DEFAULT_SORT_DATA]));
    this.searchTerm.set(params.get('q') ?? params.get('nom') ?? '');
    this.specialtyFilter.set(params.get('specialite') ?? '');
    this.clinicFilter.set(params.get('cliniqueId') ?? '');
  }

  protected fillComponentAttributesFromResponseBody(data: IMedecin[]): IMedecin[] {
    return data;
  }

  protected fillComponentAttributesFromResponseHeader(headers: HttpHeaders): void {
    this.totalItems.set(Number(headers.get(TOTAL_COUNT_RESPONSE_HEADER)));
  }

  protected queryBackend(): void {
    const pageToLoad: number = this.page();
    const queryObject: any = {
      page: pageToLoad - 1,
      size: this.itemsPerPage(),
      sort: this.sortService.buildSortParam(this.sortState()),
      q: this.searchTerm().trim(),
      specialite: this.specialtyFilter().trim(),
    };
    if (this.clinicFilter()) {
      queryObject.cliniqueId = this.clinicFilter();
    }
    this.medecinService.medecinsParams.set(queryObject);
  }

  protected handleNavigation(page: number, sortState: SortState, query = this.searchTerm()): void {
    const queryParamsObj = {
      page,
      size: this.itemsPerPage(),
      sort: this.sortService.buildSortParam(sortState),
      q: query.trim() || null,
      specialite: this.specialtyFilter().trim() || null,
      cliniqueId: this.clinicFilter() || null,
    };

    this.router.navigate(['./'], {
      relativeTo: this.activatedRoute,
      queryParams: queryParamsObj,
    });
  }
}
