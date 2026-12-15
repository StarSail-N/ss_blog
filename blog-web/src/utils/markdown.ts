/** 【工具函数】Markdown → 安全 HTML
 *  html:false 从源头限制原始 HTML；DOMPurify 再做一次兜底，防 XSS。
 *  注意：此简化版不依赖第三方 md 库，仅做基础转换；生产建议装 markdown-it。
 */
import DOMPurify from 'dompurify'

export function renderMarkdown(source: string): string {
  const escaped = (source || '')
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  let html = escaped
    .replace(/^### (.*)$/gm, '<h3>$1</h3>')
    .replace(/^## (.*)$/gm, '<h2>$1</h2>')
    .replace(/^# (.*)$/gm, '<h1>$1</h1>')
    .replace(/^```([\w-]*)\n([\s\S]*?)^```/gm, '<pre><code class="$1">$2</code></pre>')
    .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    .replace(/^&gt; (.*)$/gm, '<blockquote>$1</blockquote>')
    .replace(/\n\n/g, '</p><p>')
  return DOMPurify.sanitize('<p>' + html + '</p>', { ADD_ATTR: ['class'] })
}
