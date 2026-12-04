import { Component, effect, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { TranslatePipe } from '@ngx-translate/core';
import { Subject, debounceTime, distinctUntilChanged } from 'rxjs';

@Component({
  selector: 'jhi-list-search',
  templateUrl: './list-search.html',
  imports: [TranslatePipe],
})
export class ListSearch {
  readonly value = input('');
  readonly searchChange = output<string>();
  readonly displayedValue = signal('');

  private readonly valuesToSearch = new Subject<string>();

  constructor() {
    effect(() => this.displayedValue.set(this.value()));
    this.valuesToSearch
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed())
      .subscribe(value => this.searchChange.emit(value));
  }

  update(value: string): void {
    this.displayedValue.set(value);
    this.valuesToSearch.next(value);
  }

  clear(): void {
    this.update('');
  }
}
