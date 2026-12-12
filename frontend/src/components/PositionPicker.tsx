"use client";

import { useState } from "react";
import { useChangePosition } from "@/lib/api/me";
import { POSITION_LABELS, POSITIONS, type Position } from "@/lib/labels";

/** O jogador escolhe a posição principal; o app nunca deduz a posição dele. */
export function PositionPicker({ current, onSaved }: { current?: Position; onSaved?: (p: Position) => void }) {
  const [selected, setSelected] = useState<Position | undefined>(current);
  const change = useChangePosition();

  return (
    <form
      className="space-y-4"
      onSubmit={(e) => {
        e.preventDefault();
        if (selected) {
          change.mutate(selected, { onSuccess: (p) => onSaved?.(p) });
        }
      }}
    >
      <fieldset className="space-y-2">
        <legend className="mb-2 text-sm text-muted">Qual posição você mais joga?</legend>
        {POSITIONS.map((p) => (
          <label
            key={p}
            className="flex cursor-pointer items-center gap-3 rounded border border-border px-3 py-2 has-checked:border-accent"
          >
            <input
              type="radio"
              name="position"
              value={p}
              checked={selected === p}
              onChange={() => setSelected(p)}
              className="accent-(--accent)"
            />
            {POSITION_LABELS[p]}
          </label>
        ))}
      </fieldset>
      {change.isError && (
        <p role="alert" className="text-sm text-bad">
          Não foi possível salvar a posição. Tente de novo.
        </p>
      )}
      <button
        type="submit"
        disabled={!selected || selected === current || change.isPending}
        className="rounded bg-accent px-4 py-2 font-medium text-white disabled:opacity-50"
      >
        {change.isPending ? "Salvando…" : "Salvar posição"}
      </button>
    </form>
  );
}
