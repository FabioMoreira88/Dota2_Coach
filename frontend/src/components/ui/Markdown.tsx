import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";

/** Relatórios e textos do coach, que o backend gera em Markdown (com tabelas). */
export function Markdown({ children }: { children: string }) {
  return (
    <div className="markdown">
      <ReactMarkdown remarkPlugins={[remarkGfm]}>{children}</ReactMarkdown>
    </div>
  );
}
