import { Suspense } from "react";
import { Home } from "@/components/Home";
import { LoginStatus } from "@/components/LoginStatus";

export default function Page() {
  return (
    <div className="space-y-6">
      <Suspense fallback={null}>
        <LoginStatus />
      </Suspense>
      <Home />
    </div>
  );
}
