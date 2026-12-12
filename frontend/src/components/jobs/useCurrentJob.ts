"use client";

import { useState } from "react";
import { isActive, type Job, useRecentJobs } from "@/lib/api/jobs";

/**
 * Job que o card acompanha: o que acabou de começar nesta página ou, depois de recarregar, o que ainda está rodando.
 */
export function useCurrentJob(type: NonNullable<Job["type"]>, matchId?: number) {
  const [started, setStarted] = useState<number | undefined>();
  const recent = useRecentJobs();
  const running = recent.data?.find(
    (j) => j.type === type && isActive(j) && (matchId == null || j.matchId === matchId),
  );
  const anyRunning = recent.data?.some(isActive) ?? false;
  return { jobId: started ?? running?.id, setStarted, anyRunning };
}
