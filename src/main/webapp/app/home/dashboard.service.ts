import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';

import { Observable } from 'rxjs';

import { serverApiUrl } from 'app/config';

export interface IAnimalCountResponse {
  totalAnimals: number;
}

export interface IAppointmentCountResponse {
  totalAppointments: number;
}

@Service()
export class DashboardService {
  private readonly http = inject(HttpClient);

  getAnimalCount(): Observable<IAnimalCountResponse> {
    return this.http.get<IAnimalCountResponse>(`${serverApiUrl}api/dashboard/animals/count`);
  }

  getTodayAppointmentCount(): Observable<IAppointmentCountResponse> {
    return this.http.get<IAppointmentCountResponse>(`${serverApiUrl}api/dashboard/appointments/today`);
  }
}
