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
import { TranslateDirective } from 'app/shared/language';
import { ItemCount } from 'app/shared/pagination';
import { ListSearch } from 'app/shared/search/list-search';
import { SortByDirective, SortDirective, SortService, type SortState, sortStateSignal } from 'app/shared/sort';
import { IClinique } from '../clinique.model';
import { CliniqueDeleteDialog } from '../delete/clinique-delete-dialog';
import { CliniqueService } from '../service/clinique.service';

@Component({
  selector: 'jhi-clinique',
  templateUrl: './clinique.html',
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
export class Clinique {
  readonly cliniques = signal<IClinique[]>([]);
  readonly searchTerm = signal('');

  sortState = sortStateSignal({});

  readonly itemsPerPage = signal(ITEMS_PER_PAGE);
  readonly totalItems = signal(0);
  readonly page = signal(1);

  readonly router = inject(Router);
  protected readonly cliniqueService = inject(CliniqueService);
  // eslint-disable-next-line @typescript-eslint/member-ordering
  readonly isLoading = this.cliniqueService.cliniquesResource.isLoading;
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
      const headers = this.cliniqueService.cliniquesResource.headers();
      if (headers) {
        this.fillComponentAttributesFromResponseHeader(headers);
      }
    });
    effect(() => {
      this.cliniques.set(this.fillComponentAttributesFromResponseBody([...this.cliniqueService.cliniques()]));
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

  trackId = (item: IClinique): number => this.cliniqueService.getCliniqueIdentifier(item);

  delete(clinique: IClinique): void {
    const modalRef = this.modalService.open(CliniqueDeleteDialog, { size: 'lg', backdrop: 'static' });
    modalRef.componentInstance.clinique = clinique;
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
    const currentQuery =
      this.activatedRoute.snapshot.queryParamMap.get('q')?.trim() ?? this.activatedRoute.snapshot.queryParamMap.get('nom')?.trim() ?? '';
    if (normalizedQuery !== currentQuery) {
      this.handleNavigation(1, this.sortState(), normalizedQuery);
    }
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
  }

  protected fillComponentAttributesFromResponseBody(data: IClinique[]): IClinique[] {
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
    };
    this.cliniqueService.cliniquesParams.set(queryObject);
  }

  protected handleNavigation(page: number, sortState: SortState, query = this.searchTerm()): void {
    const queryParamsObj = {
      page,
      size: this.itemsPerPage(),
      sort: this.sortService.buildSortParam(sortState),
      q: query.trim() || null,
    };

    this.router.navigate(['./'], {
      relativeTo: this.activatedRoute,
      queryParams: queryParamsObj,
    });
  }
}
