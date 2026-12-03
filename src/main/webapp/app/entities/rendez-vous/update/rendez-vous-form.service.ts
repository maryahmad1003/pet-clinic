import { Service } from '@angular/core';
import { AbstractControl, FormControl, FormGroup, ValidationErrors, Validators } from '@angular/forms';

import dayjs from 'dayjs/esm';

import { IRendezVous, NewRendezVous } from '../rendez-vous.model';

/**
 * A partial Type with required key is used as form input.
 */
type PartialWithRequiredKeyOf<T extends { id: unknown }> = Partial<Omit<T, 'id'>> & { id: T['id'] };

/**
 * Type for createFormGroup and resetForm argument.
 * It accepts IRendezVous for edit and NewRendezVousFormGroupInput for create.
 */
type RendezVousFormGroupInput = IRendezVous | PartialWithRequiredKeyOf<NewRendezVous>;

type RendezVousFormDefaults = Pick<NewRendezVous, 'id'>;

type RendezVousFormGroupContent = {
  id: FormControl<IRendezVous['id'] | NewRendezVous['id']>;
  date: FormControl<IRendezVous['date']>;
  heure: FormControl<IRendezVous['heure']>;
  motif: FormControl<IRendezVous['motif']>;
  animal: FormControl<IRendezVous['animal']>;
  medecin: FormControl<IRendezVous['medecin']>;
  clinique: FormControl<IRendezVous['clinique']>;
};

function dateNotInPast(control: AbstractControl): ValidationErrors | null {
  const value = control.value;
  if (!dayjs.isDayjs(value)) {
    return null;
  }
  return value.startOf('day').isBefore(dayjs().startOf('day')) ? { pastDate: true } : null;
}

function appointmentTimeNotInPast(control: AbstractControl): ValidationErrors | null {
  const date = control.get('date')?.value;
  const heure = control.get('heure')?.value;
  if (!dayjs.isDayjs(date) || typeof heure !== 'string' || !/^([01]\d|2[0-3]):[0-5]\d$/.test(heure)) {
    return null;
  }

  const [hours, minutes] = heure.split(':').map(Number);
  const appointment = date.hour(hours).minute(minutes).second(0).millisecond(0);
  return appointment.isBefore(dayjs()) ? { pastAppointment: true } : null;
}

function medecinAndCliniqueMatch(control: AbstractControl): ValidationErrors | null {
  const medecin = control.get('medecin')?.value;
  const clinique = control.get('clinique')?.value;
  if (!medecin) {
    return null;
  }
  const medecinCliniqueId = medecin.clinique?.id;
  if (medecinCliniqueId === undefined || medecinCliniqueId === null) {
    return { clinicMismatch: true };
  }
  if (!clinique) {
    return null;
  }
  return medecinCliniqueId === clinique.id ? null : { clinicMismatch: true };
}

export type RendezVousFormGroup = FormGroup<RendezVousFormGroupContent>;

@Service()
export class RendezVousFormService {
  createRendezVousFormGroup(rendezVous?: RendezVousFormGroupInput): RendezVousFormGroup {
    const rendezVousRawValue = {
      ...this.getFormDefaults(),
      ...(rendezVous ?? { id: null }),
    };

    const formGroup = new FormGroup<RendezVousFormGroupContent>({
      id: new FormControl(
        { value: rendezVousRawValue.id, disabled: true },
        {
          nonNullable: true,
          validators: [Validators.required],
        },
      ),
      date: new FormControl(rendezVousRawValue.date, {
        validators: [Validators.required, dateNotInPast],
      }),
      heure: new FormControl(rendezVousRawValue.heure, {
        validators: [
          Validators.required,
          Validators.pattern('^([01]\\d|2[0-3]):[0-5]\\d$'), // NOSONAR
        ],
      }),
      motif: new FormControl(rendezVousRawValue.motif, {
        validators: [Validators.required, Validators.maxLength(500)],
      }),
      animal: new FormControl(rendezVousRawValue.animal, { validators: [Validators.required] }),
      medecin: new FormControl(rendezVousRawValue.medecin, { validators: [Validators.required] }),
      clinique: new FormControl(rendezVousRawValue.clinique, { validators: [Validators.required] }),
    });
    formGroup.addValidators([medecinAndCliniqueMatch, appointmentTimeNotInPast]);
    return formGroup;
  }

  getRendezVous(form: RendezVousFormGroup): IRendezVous | NewRendezVous {
    return form.getRawValue();
  }

  resetForm(form: RendezVousFormGroup, rendezVous: RendezVousFormGroupInput): void {
    const rendezVousRawValue = { ...this.getFormDefaults(), ...rendezVous };
    form.reset({
      ...rendezVousRawValue,
      id: { value: rendezVousRawValue.id, disabled: true },
    });
  }

  private getFormDefaults(): RendezVousFormDefaults {
    return {
      id: null,
    };
  }
}
