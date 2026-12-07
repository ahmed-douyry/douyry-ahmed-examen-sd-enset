import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { ApiService, apiErrorMessage } from '../../core/api.service';
import { ChatResponse } from '../../core/models';

interface ChatEntry {
  id: number;
  role: 'user' | 'assistant';
  content: string;
  createdAt: Date;
}

@Component({
  selector: 'app-chat-page',
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule],
  templateUrl: './chat.page.html'
})
export class ChatPage {
  private readonly api = inject(ApiService);
  private readonly formBuilder = inject(FormBuilder);
  private nextEntryId = 0;

  readonly entries = signal<ChatEntry[]>([]);
  readonly sending = signal(false);
  readonly chatError = signal('');
  readonly form = this.formBuilder.nonNullable.group({
    message: ['', [Validators.required, Validators.maxLength(4000)]]
  });
  readonly examples = [
    'Liste les virements et leurs états.',
    'Quels bénéficiaires sont enregistrés ?'
  ];

  useExample(message: string): void {
    this.form.controls.message.setValue(message);
    this.form.controls.message.markAsDirty();
  }

  async submit(): Promise<void> {
    const message = this.form.controls.message.value.trim();
    if (!message || this.form.invalid) {
      this.form.controls.message.markAsTouched();
      return;
    }

    this.chatError.set('');
    this.entries.update((entries) => [
      ...entries,
      { id: this.nextEntryId++, role: 'user', content: message, createdAt: new Date() }
    ]);
    this.form.reset({ message: '' });
    this.sending.set(true);

    try {
      const response: ChatResponse = await firstValueFrom(this.api.sendChatMessage(message));
      if (!response.answer.trim()) {
        this.chatError.set('Le service a renvoyé une réponse vide. Aucune réponse n’a été affichée.');
        return;
      }
      this.entries.update((entries) => [
        ...entries,
        {
          id: this.nextEntryId++,
          role: 'assistant',
          content: response.answer,
          createdAt: new Date()
        }
      ]);
    } catch (error: unknown) {
      this.chatError.set(
        apiErrorMessage(
          error,
          'Le service conversationnel est indisponible. Aucune réponse n’a été générée.'
        )
      );
    } finally {
      this.sending.set(false);
    }
  }
}
