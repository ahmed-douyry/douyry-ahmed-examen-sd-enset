import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { FeedbackService } from './core/feedback.service';

@Component({
  selector: 'app-toast-region',
  standalone: true,
  template: `
    <div class="toast-region" aria-live="polite" aria-atomic="false">
      @for (toast of feedback.toasts(); track toast.id) {
        <div
          class="toast-message"
          [class.toast-success]="toast.kind === 'success'"
          [class.toast-error]="toast.kind === 'error'"
          [class.toast-info]="toast.kind === 'info'"
          [attr.role]="toast.kind === 'error' ? 'alert' : 'status'"
        >
          <span class="toast-indicator" aria-hidden="true"></span>
          <span class="toast-text">{{ toast.message }}</span>
          <button
            type="button"
            class="toast-close"
            aria-label="Fermer la notification"
            (click)="feedback.dismiss(toast.id)"
          >
            ×
          </button>
        </div>
      }
    </div>
  `,
  imports: []
})
export class ToastRegionComponent {
  protected readonly feedback = inject(FeedbackService);
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet, ToastRegionComponent],
  templateUrl: './app.html',
})
export class App {}
