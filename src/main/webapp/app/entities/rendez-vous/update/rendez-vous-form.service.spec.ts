import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { TestBed } from '@angular/core/testing';

import dayjs from 'dayjs/esm';

import { sampleWithNewData, sampleWithRequiredData } from '../rendez-vous.test-samples';

import { RendezVousFormService } from './rendez-vous-form.service';

describe('RendezVous Form Service', () => {
  let service: RendezVousFormService;

  beforeEach(() => {
    service = TestBed.inject(RendezVousFormService);
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  describe('Service methods', () => {
    describe('createRendezVousFormGroup', () => {
      it('should create a new form with FormControl', () => {
        const formGroup = service.createRendezVousFormGroup();

        expect(formGroup.controls).toEqual(
          expect.objectContaining({
            id: expect.any(Object),
            date: expect.any(Object),
            heure: expect.any(Object),
            motif: expect.any(Object),
            animal: expect.any(Object),
            medecin: expect.any(Object),
            clinique: expect.any(Object),
          }),
        );
      });

      it('passing IRendezVous should create a new form with FormGroup', () => {
        const formGroup = service.createRendezVousFormGroup(sampleWithRequiredData);

        expect(formGroup.controls).toEqual(
          expect.objectContaining({
            id: expect.any(Object),
            date: expect.any(Object),
            heure: expect.any(Object),
            motif: expect.any(Object),
            animal: expect.any(Object),
            medecin: expect.any(Object),
            clinique: expect.any(Object),
          }),
        );
      });
    });

    describe('getRendezVous', () => {
      it('should return NewRendezVous for default RendezVous initial value', () => {
        const formGroup = service.createRendezVousFormGroup(sampleWithNewData);

        const rendezVous = service.getRendezVous(formGroup);

        expect(rendezVous).toMatchObject(sampleWithNewData);
      });

      it('should return NewRendezVous for empty RendezVous initial value', () => {
        const formGroup = service.createRendezVousFormGroup();

        const rendezVous = service.getRendezVous(formGroup);

        expect(rendezVous).toMatchObject({});
      });

      it('should return IRendezVous', () => {
        const formGroup = service.createRendezVousFormGroup(sampleWithRequiredData);

        const rendezVous = service.getRendezVous(formGroup);

        expect(rendezVous).toMatchObject(sampleWithRequiredData);
      });
    });

    describe('resetForm', () => {
      it('passing IRendezVous should not enable id FormControl', () => {
        const formGroup = service.createRendezVousFormGroup();
        expect(formGroup.controls.id.disabled).toBe(true);

        service.resetForm(formGroup, sampleWithRequiredData);

        expect(formGroup.controls.id.disabled).toBe(true);
      });

      it('passing NewRendezVous should disable id FormControl', () => {
        const formGroup = service.createRendezVousFormGroup(sampleWithRequiredData);
        expect(formGroup.controls.id.disabled).toBe(true);

        service.resetForm(formGroup, { id: null });

        expect(formGroup.controls.id.disabled).toBe(true);
      });
    });

    describe('business validation', () => {
      it('rejects an appointment earlier today', () => {
        vi.useFakeTimers();
        vi.setSystemTime(new Date(2026, 11, 3, 12, 0));
        const form = service.createRendezVousFormGroup();

        form.controls.date.setValue(dayjs(new Date(2026, 11, 3)));
        form.controls.heure.setValue('11:59');

        expect(form.errors?.pastAppointment).toBe(true);
      });

      it('accepts an appointment later today', () => {
        vi.useFakeTimers();
        vi.setSystemTime(new Date(2026, 11, 3, 12, 0));
        const form = service.createRendezVousFormGroup();

        form.controls.date.setValue(dayjs(new Date(2026, 11, 3)));
        form.controls.heure.setValue('12:01');

        expect(form.errors?.pastAppointment).toBeUndefined();
      });

      it('requires the animal, doctor and clinic', () => {
        const form = service.createRendezVousFormGroup();

        expect(form.controls.animal.errors?.required).toBe(true);
        expect(form.controls.medecin.errors?.required).toBe(true);
        expect(form.controls.clinique.errors?.required).toBe(true);
      });

      it('rejects a clinic that does not belong to the selected doctor', () => {
        const form = service.createRendezVousFormGroup();
        form.controls.medecin.setValue({ id: 1, clinique: { id: 10 } });
        form.controls.clinique.setValue({ id: 11 });

        expect(form.errors?.clinicMismatch).toBe(true);
      });

      it('rejects a selected doctor without a clinic', () => {
        const form = service.createRendezVousFormGroup();
        form.controls.medecin.setValue({ id: 1 });

        expect(form.errors?.clinicMismatch).toBe(true);
      });
    });
  });
});
