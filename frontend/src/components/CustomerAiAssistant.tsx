import React, { useState } from 'react';
import { Bot, Loader2, Send, Sparkles, X } from 'lucide-react';
import { apiRequest } from '../api';

interface ChatMessage {
  role: 'assistant' | 'customer';
  text: string;
}

export const CustomerAiAssistant: React.FC = () => {
  const [isOpen, setIsOpen] = useState(false);
  const [message, setMessage] = useState('');
  const [isSending, setIsSending] = useState(false);
  const [messages, setMessages] = useState<ChatMessage[]>([
    {
      role: 'assistant',
      text: 'Hi! I’m Iflow AI. I can explain your InsureFlow AD&D policy, enrollment, premiums, claims, and coverage benefits.'
    }
  ]);

  const sendMessage = async (event?: React.FormEvent) => {
    event?.preventDefault();
    const question = message.trim();
    if (!question || isSending) return;

    setMessage('');
    setMessages((current) => [...current, { role: 'customer', text: question }]);
    setIsSending(true);
    try {
      const response = await apiRequest<{ reply: string }>('/customer/ai/chat', {
        method: 'POST',
        body: JSON.stringify({ message: question })
      });
      setMessages((current) => [...current, { role: 'assistant', text: response.reply }]);
    } catch (error: unknown) {
      const text = error instanceof Error ? error.message : 'I could not answer right now. Please try again.';
      setMessages((current) => [...current, { role: 'assistant', text }]);
    } finally {
      setIsSending(false);
    }
  };

  return (
    <>
      <button
        type="button"
        onClick={() => setIsOpen(true)}
        className="fixed bottom-6 right-6 z-40 inline-flex items-center gap-2 rounded-full bg-[#5A6644] px-4 py-3 text-sm font-bold text-white shadow-lg transition hover:bg-[#495436]"
        aria-label="Open Iflow AI assistant"
      >
        <Sparkles className="h-4 w-4" />
        Iflow AI
      </button>

      {isOpen && (
        <div className="fixed inset-0 z-50 flex items-end justify-end bg-stone-900/20 p-4 sm:items-end sm:p-6">
          <section className="flex h-[min(680px,calc(100vh-2rem))] w-full max-w-md flex-col overflow-hidden rounded-3xl border border-[#D8CBB9] bg-[#F7F2EB] shadow-2xl">
            <header className="flex items-center justify-between bg-[#5A6644] px-5 py-4 text-white">
              <div className="flex items-center gap-3">
                <div className="rounded-xl bg-white/15 p-2"><Bot className="h-5 w-5" /></div>
                <div>
                  <h2 className="font-black">Iflow AI</h2>
                  <p className="text-[11px] text-[#D8E2C8]">InsureFlow policy assistant</p>
                </div>
              </div>
              <button type="button" onClick={() => setIsOpen(false)} className="rounded-lg p-1.5 hover:bg-white/15" aria-label="Close Iflow AI">
                <X className="h-5 w-5" />
              </button>
            </header>

            <div className="flex-1 space-y-3 overflow-y-auto p-4">
              {messages.map((chat, index) => (
                <div key={`${chat.role}-${index}`} className={`flex ${chat.role === 'customer' ? 'justify-end' : 'justify-start'}`}>
                  <div className={`max-w-[88%] whitespace-pre-wrap rounded-2xl px-3.5 py-2.5 text-xs leading-relaxed ${
                    chat.role === 'customer'
                      ? 'rounded-br-md bg-[#8B9A6E] text-white'
                      : 'rounded-bl-md border border-[#D8CBB9] bg-white text-stone-700'
                  }`}>
                    {chat.text}
                  </div>
                </div>
              ))}
              {isSending && (
                <div className="flex items-center gap-2 text-xs text-stone-500"><Loader2 className="h-4 w-4 animate-spin" /> Iflow AI is checking your policy context...</div>
              )}
            </div>

            <form onSubmit={sendMessage} className="border-t border-[#D8CBB9] bg-white/60 p-3">
              <div className="flex items-end gap-2">
                <textarea
                  value={message}
                  onChange={(event) => setMessage(event.target.value)}
                  placeholder="Ask about your AD&D policy..."
                  rows={2}
                  maxLength={2000}
                  className="min-h-[44px] flex-1 resize-none rounded-xl border border-[#D8CBB9] bg-white px-3 py-2 text-xs text-stone-800 outline-none focus:ring-2 focus:ring-[#8B9A6E]"
                />
                <button type="submit" disabled={!message.trim() || isSending} className="rounded-xl bg-[#5A6644] p-3 text-white transition hover:bg-[#495436] disabled:cursor-not-allowed disabled:opacity-50" aria-label="Send question">
                  <Send className="h-4 w-4" />
                </button>
              </div>
              <p className="mt-1.5 text-[10px] text-stone-500">Iflow AI answers InsureFlow insurance questions only.</p>
            </form>
          </section>
        </div>
      )}
    </>
  );
};
