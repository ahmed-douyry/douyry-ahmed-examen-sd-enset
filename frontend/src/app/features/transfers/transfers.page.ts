import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, ElementRef, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ReactiveFormsModule, FormBuilder, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService, apiErrorMessage } from '../../core/api.service';
import { FeedbackService } from '../../core/feedback.service';
import { Beneficiary, CreateTransferRequest, Transfer, TransferStatus, TransferType } from '../../core/models';

function amountAboveHundred(control: AbstractControl): ValidationErrors | null {
  const raw = String(control.value ?? '').replace(',', '.');
  if (!raw) {
    return null;
  }
  const amount = Number(raw);
  return Number.isFinite(amount) && amount > 100 ? null : { minimumAmount: true };
}

@Component({
  selector: 'app-transfers-page',
  standalone: true,
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule],
  templateUrl: './transfers.page.html'
})
export class TransfersPage implements OnInit {
  @ViewChild('cancelDialog') private cancelDialog?: ElementRef<HTMLDialogElement>;

  private readonly api = inject(ApiService);
  private readonly feedback = inject(FeedbackService);
  private readonly formBuilder = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private highlightTimer?: ReturnType<typeof setTimeout>;

  readonly beneficiaries = signal<Beneficiary[]>([]);
  readonly transfers = signal<Transfer[]>([]);
  readonly selectedBeneficiaryId = signal('');
  readonly loading = signal(true);
  readonly loaded = signal(false);
  readonly beneficiariesLoading = signal(true);
  readonly refreshing = signal(false);
  readonly saving = signal(false);
  readonly formOpen = signal(false);
  readonly loadError = signal('');
  readonly beneficiaryError = signal('');
  readonly projectionNotice = signal('');
  readonly highlightedId = signal('');
  readonly updatingIds = signal<string[]>([]);
  readonly pendingCancellationId = signal('');
  readonly pendingCount = computed(
    () => this.transfers().filter((transfer) => transfer.status === 'PENDING').length
  );
  readonly statusLabels: Record<TransferStatus, string> = {
    PENDING: 'En attente',
    EXECUTED: 'Exécuté',
    REJECTED: 'Refusé',
    CANCELED: 'Annulé'
  };
  readonly types: TransferType[] = ['NORMAL', 'INSTANTANE'];

  readonly form = this.formBuilder.nonNullable.group({
    beneficiaryId: ['', Validators.required],
    sourceRib: ['', [Validators.required, Validators.pattern(/^(?!0{24}$)[0-9]{24}$/)]],
    amount: [
      '',
      [
        Validators.required,
        Validators.pattern(/^\d+(?:[.,]\d{1,2})?$/),
        amountAboveHundred
      ]
    ],
    description: ['', [Validators.required, Validators.maxLength(500)]],
    type: ['NORMAL' as TransferType, Validators.required]
  });

  ngOnInit(): void {
    this.selectedBeneficiaryId.set(
      this.route.snapshot.queryParamMap.get('beneficiaryId') ?? ''
    );
    this.form.controls.beneficiaryId.setValue(this.selectedBeneficiaryId());
    void this.loadBeneficiaries();
    void this.reloadTransfers();

    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const beneficiaryId = params.get('beneficiaryId') ?? '';
      if (beneficiaryId !== this.selectedBeneficiaryId()) {
        this.selectedBeneficiaryId.set(beneficiaryId);
        void this.reloadTransfers();
      }
    });
  }

  get amountControl(): AbstractControl {
    return this.form.controls.amount;
  }

  toggleForm(): void {
    const opening = !this.formOpen();
    this.formOpen.set(opening);
    this.loadError.set('');
    if (opening && this.selectedBeneficiaryId()) {
      this.form.controls.beneficiaryId.setValue(this.selectedBeneficiaryId());
    }
  }

  changeFilter(event: Event): void {
    const beneficiaryId = (event.target as HTMLSelectElement).value;
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { beneficiaryId: beneficiaryId || null },
      queryParamsHandling: 'merge'
    });
  }

  beneficiaryName(id: string): string {
    const beneficiary = this.beneficiaries().find((item) => item.id === id);
    return beneficiary
      ? `${beneficiary.prenom} ${beneficiary.nom}`
      : `Bénéficiaire ${id.slice(0, 8)}…`;
  }

  maskedRib(rib: string): string {
    return `•••• •••• •••• •••• ${rib.slice(-4)}`;
  }

  isUpdating(id: string): boolean {
    return this.updatingIds().includes(id);
  }

  async submit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.loadError.set('');
    const values = this.form.getRawValue();
    const request: CreateTransferRequest = {
      ...values,
      amount: Number(values.amount.replace(',', '.'))
    };
    let id: string;

    try {
      const response = await firstValueFrom(this.api.createTransfer(request));
      id = response.id;
    } catch (error: unknown) {
      this.loadError.set(apiErrorMessage(error, 'La création du virement a échoué.'));
      this.feedback.error(this.loadError());
      this.saving.set(false);
      return;
    }
    this.saving.set(false);

    this.selectedBeneficiaryId.set(request.beneficiaryId);
    this.form.reset({
      beneficiaryId: request.beneficiaryId,
      sourceRib: '',
      amount: '',
      description: '',
      type: 'NORMAL'
    });
    this.formOpen.set(false);
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { beneficiaryId: request.beneficiaryId },
      queryParamsHandling: 'merge'
    });
    this.feedback.success('Virement créé avec l’état « En attente ».');
    this.refreshing.set(true);
    this.projectionNotice.set('');

    try {
      const result = await this.api.waitForProjection(
        () => this.api.getTransfers(request.beneficiaryId),
        (snapshot) => snapshot.some((transfer) => transfer.id === id)
      );
      this.transfers.set(result.snapshot);
      if (result.confirmed) {
        this.highlight(id);
      } else {
        this.projectionNotice.set(
          'Virement créé ; la projection de lecture tarde à apparaître. Actualisez dans quelques instants.'
        );
        this.feedback.info('La liste sera actualisée dès que la projection sera disponible.');
      }
    } catch (error: unknown) {
      this.projectionNotice.set(
        apiErrorMessage(error, 'Virement créé, mais la liste n’a pas pu être actualisée.')
      );
      this.feedback.info(this.projectionNotice());
    } finally {
      this.refreshing.set(false);
    }
  }

  async reloadTransfers(): Promise<void> {
    this.loading.set(true);
    this.loadError.set('');
    try {
      this.transfers.set(
        await firstValueFrom(this.api.getTransfers(this.selectedBeneficiaryId() || undefined))
      );
      this.loaded.set(true);
    } catch (error: unknown) {
      this.loadError.set(apiErrorMessage(error, 'Impossible de charger les virements.'));
      this.feedback.error(this.loadError());
    } finally {
      this.loading.set(false);
    }
  }

  async loadBeneficiaries(): Promise<void> {
    this.beneficiariesLoading.set(true);
    this.beneficiaryError.set('');
    try {
      this.beneficiaries.set(await firstValueFrom(this.api.getBeneficiaries()));
    } catch (error: unknown) {
      this.beneficiaryError.set(apiErrorMessage(error, 'Impossible de charger les bénéficiaires.'));
    } finally {
      this.beneficiariesLoading.set(false);
    }
  }

  requestStatusChange(id: string, status: TransferStatus): void {
    const transfer = this.transfers().find((item) => item.id === id);
    if (!transfer || transfer.status !== 'PENDING' || this.isUpdating(id)) {
      return;
    }
    if (status === 'CANCELED') {
      this.pendingCancellationId.set(id);
      this.cancelDialog?.nativeElement.showModal();
      return;
    }
    void this.changeStatus(id, status);
  }

  confirmCancellation(): void {
    const id = this.pendingCancellationId();
    this.cancelDialog?.nativeElement.close();
    if (id) {
      void this.changeStatus(id, 'CANCELED');
    }
  }

  closeCancellation(): void {
    this.cancelDialog?.nativeElement.close();
  }

  onCancelDialogClosed(): void {
    this.pendingCancellationId.set('');
  }

  hasFieldError(
    control: 'beneficiaryId' | 'sourceRib' | 'description' | 'amount'
  ): boolean {
    const field = this.form.controls[control];
    return field.invalid && (field.dirty || field.touched);
  }

  private async changeStatus(id: string, status: TransferStatus): Promise<void> {
    this.updatingIds.update((ids) => [...ids, id]);
    this.projectionNotice.set('');
    try {
      const response = await firstValueFrom(this.api.updateTransferStatus(id, status));
      this.transfers.update((items) =>
        items.map((transfer) =>
          transfer.id === id ? { ...transfer, status: response.status } : transfer
        )
      );
      this.feedback.success(`Virement ${this.statusLabels[status].toLowerCase()}.`);

      try {
        const result = await this.api.waitForProjection(
          () => this.api.getTransfers(this.selectedBeneficiaryId() || undefined),
          (snapshot) => snapshot.some((transfer) => transfer.id === id && transfer.status === status)
        );
        if (result.confirmed) {
          this.transfers.set(result.snapshot);
        } else {
          this.projectionNotice.set(
            'État mis à jour ; la projection de lecture tarde à refléter ce changement.'
          );
        }
      } catch (error: unknown) {
        this.projectionNotice.set(
          apiErrorMessage(error, 'État mis à jour, mais la liste n’a pas pu être actualisée.')
        );
      }
    } catch (error: unknown) {
      this.loadError.set(apiErrorMessage(error, 'Le changement d’état a échoué.'));
      this.feedback.error(this.loadError());
    } finally {
      this.updatingIds.update((ids) => ids.filter((item) => item !== id));
    }
  }

  private highlight(id: string): void {
    this.highlightedId.set(id);
    if (this.highlightTimer) {
      clearTimeout(this.highlightTimer);
    }
    this.highlightTimer = setTimeout(() => this.highlightedId.set(''), 2800);
  }
}
