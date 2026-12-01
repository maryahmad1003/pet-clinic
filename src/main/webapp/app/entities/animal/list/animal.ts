import { HttpHeaders } from '@angular/common/http';
import { Component, effect, inject, signal, untracked } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Data, ParamMap, Router, RouterLink } from '@angular/router';

import { FontAwesomeModule } from '@fortawesome/angular-fontawesome';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap/modal';
import { NgbPagination } from '@ng-bootstrap/ng-bootstrap/pagination';
import { Subject, combineLatest, debounceTime, filter, map, tap } from 'rxjs';

import { DEFAULT_SORT_DATA, ITEMS_PER_PAGE, ITEM_DELETED_EVENT, PAGE_HEADER, SORT, TOTAL_COUNT_RESPONSE_HEADER } from 'app/config';
import { Alert, AlertError } from 'app/shared/alert';
import { FormatMediumDatePipe } from 'app/shared/date';
import { TranslateDirective } from 'app/shared/language';
import { ItemCount } from 'app/shared/pagination';
import { SortByDirective, SortDirective, SortService, type SortState, sortStateSignal } from 'app/shared/sort';
import { IAnimal } from '../animal.model';
import { AnimalDeleteDialog } from '../delete/animal-delete-dialog';
import { AnimalService } from '../service/animal.service';

@Component({
  selector: 'jhi-animal',
  templateUrl: './animal.html',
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
  ],
})
export class Animal {
  readonly animals = signal<IAnimal[]>([]);

  sortState = sortStateSignal({});

  readonly itemsPerPage = signal(ITEMS_PER_PAGE);
  readonly totalItems = signal(0);
  readonly page = signal(1);
  readonly espece = signal('');

  readonly router = inject(Router);
  protected readonly animalService = inject(AnimalService);
  // eslint-disable-next-line @typescript-eslint/member-ordering
  readonly isLoading = this.animalService.animalsResource.isLoading;
  protected readonly activatedRoute = inject(ActivatedRoute);
  protected readonly activatedRouteState = toSignal(
    combineLatest([this.activatedRoute.queryParamMap, this.activatedRoute.data]).pipe(
      map(([queryParamMap, data]) => ({ queryParamMap, data })),
    ),
    { initialValue: { queryParamMap: this.activatedRoute.snapshot.queryParamMap, data: this.activatedRoute.snapshot.data } },
  );
  protected readonly sortService = inject(SortService);
  protected modalService = inject(NgbModal);

  private readonly speciesSearch = new Subject<string>();

  constructor() {
    this.speciesSearch
      .pipe(
        debounceTime(300),
        map(espece => espece.trim()),
        takeUntilDestroyed(),
      )
      .subscribe(espece => {
        const currentEspece = this.activatedRoute.snapshot.queryParamMap.get('espece')?.trim() ?? '';
        if (espece !== currentEspece) {
          this.handleNavigation(1, this.sortState(), espece);
        }
      });

    effect(() => {
      const headers = this.animalService.animalsResource.headers();
      if (headers) {
        this.fillComponentAttributesFromResponseHeader(headers);
      }
    });
    effect(() => {
      this.animals.set(this.fillComponentAttributesFromResponseBody([...this.animalService.animals()]));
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

  trackId = (item: IAnimal): number => this.animalService.getAnimalIdentifier(item);

  delete(animal: IAnimal): void {
    const modalRef = this.modalService.open(AnimalDeleteDialog, { size: 'lg', backdrop: 'static' });
    modalRef.componentInstance.animal = animal;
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

  searchEspece(espece: string): void {
    this.espece.set(espece);
    this.speciesSearch.next(espece);
  }

  resetEspece(): void {
    this.searchEspece('');
  }

  protected fillComponentAttributeFromRoute(params: ParamMap, data: Data): void {
    const page = params.get(PAGE_HEADER);
    this.page.set(+(page ?? 1));
    this.sortState.set(this.sortService.parseSortParam(params.get(SORT) ?? data[DEFAULT_SORT_DATA]));
    this.espece.set(params.get('espece') ?? '');
  }

  protected fillComponentAttributesFromResponseBody(data: IAnimal[]): IAnimal[] {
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
      espece: this.espece().trim(),
    };
    this.animalService.animalsParams.set(queryObject);
  }

  protected handleNavigation(page: number, sortState: SortState, espece = this.espece()): void {
    const queryParamsObj = {
      page,
      size: this.itemsPerPage(),
      sort: this.sortService.buildSortParam(sortState),
      espece: espece.trim() || null,
    };

    this.router.navigate(['./'], {
      relativeTo: this.activatedRoute,
      queryParams: queryParamsObj,
    });
  }
}
