import { Component, effect, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { FontAwesomeModule } from '@fortawesome/angular-fontawesome';

import { Alert, AlertError } from 'app/shared/alert';
import { TranslateDirective } from 'app/shared/language';
import { IAnimal } from 'app/entities/animal/animal.model';
import { AnimalService } from 'app/entities/animal/service/animal.service';
import { IClient } from '../client.model';
import { FormatMediumDatePipe } from 'app/shared/date';

@Component({
  selector: 'jhi-client-detail',
  templateUrl: './client-detail.html',
  imports: [FontAwesomeModule, Alert, AlertError, TranslateDirective, RouterLink, FormatMediumDatePipe],
})
export class ClientDetail {
  readonly client = input<IClient | null>(null);
  readonly animals = signal<IAnimal[]>([]);
  readonly animalsLoading = signal(false);
  readonly animalsError = signal(false);

  private readonly animalService = inject(AnimalService);

  constructor() {
    effect(onCleanup => {
      const client = this.client();
      if (!client) {
        this.animals.set([]);
        this.animalsLoading.set(false);
        this.animalsError.set(false);
        return;
      }

      this.animals.set([]);
      this.animalsLoading.set(true);
      this.animalsError.set(false);
      const subscription = this.animalService.findByClient(client.id).subscribe({
        next: animals => {
          this.animals.set(animals);
          this.animalsLoading.set(false);
        },
        error: () => {
          this.animals.set([]);
          this.animalsLoading.set(false);
          this.animalsError.set(true);
        },
      });

      onCleanup(() => subscription.unsubscribe());
    });
  }

  previousState(): void {
    globalThis.history.back();
  }
}
