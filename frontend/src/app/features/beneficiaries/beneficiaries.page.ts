import { Component, OnInit, inject, signal } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { ApiService, apiErrorMessage } from '../../core/api.service';
import { FeedbackService } from '../../core/feedback.service';
import { Beneficiary, PersonType } from '../../core/models';

@Component({
  selector: 'app-beneficiaries-page',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './beneficiaries.page.html'
})
export class BeneficiariesPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly feedback = inject(FeedbackService);
  private readonly formBuilder = inject(FormBuilder);
  private highlightTimer?: ReturnType<typeof setTimeout>;

  readonly beneficiaries = signal<Beneficiary[]>([]);
  readonly loading = signal(true);
  readonly loaded = signal(false);
  readonly refreshing = signal(false);
  readonly saving = signal(false);
  readonly formOpen = signal(false);
  readonly loadError = signal('');
  readonly projectionNotice = signal('');
  readonly highlightedId = signal('');
  readonly personTypes: PersonType[] = ['PHYSIQUE', 'MORALE'];

  readonly form = this.formBuilder.nonNullable.group({
    nom: ['', [Validators.required, Validators.maxLength(100)]],
    prenom: ['', [Validators.required, Validators.maxLength(100)]],
    rib: ['', [Validators.required, Validators.pattern(/^(?!0{24}$)[0-9]{24}$/)]],
    typePersonne: ['PHYSIQUE' as PersonType, Validators.required]
  });

  ngOnInit(): void {
    void this.reload();
  }

  toggleForm(): void {
    this.formOpen.update((open) => !open);
    this.loadError.set('');
  }

  hasError(control: 'nom' | 'prenom' | 'rib'): boolean {
    const field = this.form.controls[control];
    return field.invalid && (field.dirty || field.touched);
  }

  async submit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.loadError.set('');
    let id: string;
    try {
      const request = this.form.getRawValue();
      const response = await firstValueFrom(this.api.createBeneficiary(request));
      id = response.id;
    } catch (error: unknown) {
      this.loadError.set(apiErrorMessage(error, 'La création du bénéficiaire a échoué.'));
      this.feedback.error(this.loadError());
      this.saving.set(false);
      return;
    }
    this.saving.set(false);

    this.form.reset({ nom: '', prenom: '', rib: '', typePersonne: 'PHYSIQUE' });
    this.formOpen.set(false);
    this.feedback.success('Bénéficiaire créé.');
    this.refreshing.set(true);
    this.projectionNotice.set('');

    try {
      const result = await this.api.waitForProjection(
        () => this.api.getBeneficiaries(),
        (snapshot) => snapshot.some((beneficiary) => beneficiary.id === id)
      );
      this.beneficiaries.set(result.snapshot);
      if (result.confirmed) {
        this.highlight(id);
      } else {
        this.projectionNotice.set(
          'Création confirmée ; la projection de lecture tarde à apparaître. Actualisez dans quelques instants.'
        );
        this.feedback.info('La liste sera actualisée dès que la projection sera disponible.');
      }
    } catch (error: unknown) {
      this.projectionNotice.set(
        apiErrorMessage(error, 'Bénéficiaire créé, mais la liste n’a pas pu être actualisée.')
      );
      this.feedback.info(this.projectionNotice());
    } finally {
      this.refreshing.set(false);
    }
  }

  async reload(): Promise<void> {
    this.loading.set(true);
    this.loadError.set('');
    try {
      this.beneficiaries.set(await firstValueFrom(this.api.getBeneficiaries()));
      this.loaded.set(true);
    } catch (error: unknown) {
      this.loadError.set(apiErrorMessage(error, 'Impossible de charger les bénéficiaires.'));
      this.feedback.error(this.loadError());
    } finally {
      this.loading.set(false);
    }
  }

  maskedRib(rib: string): string {
    return `•••• •••• •••• •••• ${rib.slice(-4)}`;
  }

  private highlight(id: string): void {
    this.highlightedId.set(id);
    if (this.highlightTimer) {
      clearTimeout(this.highlightTimer);
    }
    this.highlightTimer = setTimeout(() => this.highlightedId.set(''), 2800);
  }
}
