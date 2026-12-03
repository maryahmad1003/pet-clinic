import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { AccountService } from 'app/core/auth';
import { TranslateDirective } from 'app/shared/language';
import { DashboardService } from './dashboard.service';

@Component({
  selector: 'jhi-home',
  templateUrl: './home.html',
  styleUrl: './home.scss',
  imports: [TranslateDirective, RouterLink],
})
export default class Home implements OnInit {
  public readonly account = inject(AccountService).account;
  readonly totalAnimals = signal<number | null>(null);
  readonly animalCountLoading = signal(true);
  readonly animalCountError = signal(false);
  readonly totalAppointments = signal<number | null>(null);
  readonly appointmentCountLoading = signal(true);
  readonly appointmentCountError = signal(false);

  private readonly router = inject(Router);
  private readonly dashboardService = inject(DashboardService);
  private readonly destroyRef = inject(DestroyRef);

  ngOnInit(): void {
    this.dashboardService
      .getAnimalCount()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: response => {
          this.totalAnimals.set(response.totalAnimals);
          this.animalCountLoading.set(false);
        },
        error: () => {
          this.animalCountError.set(true);
          this.animalCountLoading.set(false);
        },
      });

    this.dashboardService
      .getTodayAppointmentCount()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: response => {
          this.totalAppointments.set(response.totalAppointments);
          this.appointmentCountLoading.set(false);
        },
        error: () => {
          this.appointmentCountError.set(true);
          this.appointmentCountLoading.set(false);
        },
      });
  }

  login(): void {
    this.router.navigate(['/login']);
  }
}
