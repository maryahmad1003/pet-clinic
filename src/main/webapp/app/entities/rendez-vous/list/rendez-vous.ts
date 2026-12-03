import { HttpHeaders } from '@angular/common/http';
import { Component, effect, inject, signal, untracked } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Data, ParamMap, Router, RouterLink } from '@angular/router';

import { FontAwesomeModule } from '@fortawesome/angular-fontawesome';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap/modal';
import { NgbPagination } from '@ng-bootstrap/ng-bootstrap/pagination';
import { combineLatest, filter, map, tap } from 'rxjs';

import { DEFAULT_SORT_DATA, ITEMS_PER_PAGE, ITEM_DELETED_EVENT, PAGE_HEADER, SORT, TOTAL_COUNT_RESPONSE_HEADER } from 'app/config';
import { Alert, AlertError } from 'app/shared/alert';
import { FormatMediumDatePipe } from 'app/shared/date';
import { TranslateDirective } from 'app/shared/language';
import { ItemCount } from 'app/shared/pagination';
import { ListSearch } from 'app/shared/search/list-search';
import { SortByDirective, SortDirective, SortService, type SortState, sortStateSignal } from 'app/shared/sort';
import { RendezVousDeleteDialog } from '../delete/rendez-vous-delete-dialog';
import { IRendezVous } from '../rendez-vous.model';
import { RendezVousService } from '../service/rendez-vous.service';

@Component({
  selector: 'jhi-rendez-vous',
  templateUrl: './rendez-vous.html',
  imports: [
    RouterLink,
    FontAwesomeModule,
    AlertError,
    Alert,
    SortDirective,
    SortByDirective,
    TranslateDirective,
    FormatMediumDatePipe,
    NgbPagination,
    ItemCount,
    ListSearch,
  ],
})
export class RendezVous {
  readonly rendezVouses = signal<IRendezVous[]>([]);
  readonly dateFilter = signal('');
  readonly searchTerm = signal('');

  sortState = sortStateSignal({});

  readonly itemsPerPage = signal(ITEMS_PER_PAGE);
  readonly totalItems = signal(0);
  readonly page = signal(1);

  readonly router = inject(Router);
  protected readonly rendezVousService = inject(RendezVousService);
  // eslint-disable-next-line @typescript-eslint/member-ordering
  readonly isLoading = this.rendezVousService.rendezVousesResource.isLoading;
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
    effect(() => {
      const headers = this.rendezVousService.rendezVousesResource.headers();
      if (headers) {
        this.fillComponentAttributesFromResponseHeader(headers);
      }
    });
    effect(() => {
      this.rendezVouses.set(this.fillComponentAttributesFromResponseBody([...this.rendezVousService.rendezVouses()]));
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

  trackId = (item: IRendezVous): number => this.rendezVousService.getRendezVousIdentifier(item);

  delete(rendezVous: IRendezVous): void {
    const modalRef = this.modalService.open(RendezVousDeleteDialog, { size: 'lg', backdrop: 'static' });
    modalRef.componentInstance.rendezVous = rendezVous;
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

  navigateToWithComponentValues(event: SortState): void {
    this.handleNavigation(this.page(), event);
  }

  navigateToPage(page: number): void {
    this.handleNavigation(page, this.sortState());
  }

  onDateFilterChange(date: string): void {
    this.dateFilter.set(date);
    const sortState = date ? { predicate: 'heure', order: 'asc' as const } : this.sortState();
    this.sortState.set(sortState);
    this.handleNavigation(1, sortState);
  }

  search(query: string): void {
    const normalizedQuery = query.trim();
    this.searchTerm.set(normalizedQuery);
    const currentQuery = this.activatedRoute.snapshot.queryParamMap.get('q')?.trim() ?? '';
    if (normalizedQuery !== currentQuery) {
      this.handleNavigation(1, this.sortState(), normalizedQuery);
    }
  }

  protected fillComponentAttributeFromRoute(params: ParamMap, data: Data): void {
    const page = params.get(PAGE_HEADER);
    this.page.set(+(page ?? 1));
    const date = params.get('date') ?? '';
    this.dateFilter.set(date);
    this.searchTerm.set(params.get('q') ?? '');
    const defaultSort = date ? 'heure,asc' : data[DEFAULT_SORT_DATA];
    this.sortState.set(this.sortService.parseSortParam(params.get(SORT) ?? defaultSort));
  }

  protected fillComponentAttributesFromResponseBody(data: IRendezVous[]): IRendezVous[] {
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
      eagerload: true,
      sort: this.sortService.buildSortParam(this.sortState()),
    };
    if (this.dateFilter()) {
      queryObject.date = this.dateFilter();
    }
    queryObject.q = this.searchTerm().trim();
    this.rendezVousService.rendezVousesParams.set(queryObject);
  }

  protected handleNavigation(page: number, sortState: SortState, query = this.searchTerm()): void {
    const queryParamsObj = {
      page,
      size: this.itemsPerPage(),
      sort: this.sortService.buildSortParam(sortState),
      ...(this.dateFilter() ? { date: this.dateFilter() } : {}),
      q: query.trim() || null,
    };

    this.router.navigate(['./'], {
      relativeTo: this.activatedRoute,
      queryParams: queryParamsObj,
    });
  }
}
