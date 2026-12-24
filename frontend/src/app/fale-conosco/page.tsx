import type { Metadata } from "next";
import { FaleConosco } from "@/components/atendimento/FaleConosco";

export const metadata: Metadata = { title: "Fale conosco · Raio-X Coach" };

export default function FaleConoscoPage() {
  return <FaleConosco />;
}
