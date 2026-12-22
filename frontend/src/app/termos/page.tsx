import type { Metadata } from "next";
import { Termos } from "@/components/termos/Termos";

export const metadata: Metadata = { title: "Termos de uso · Raio-X Coach" };

export default function TermosPage() {
  return <Termos />;
}
