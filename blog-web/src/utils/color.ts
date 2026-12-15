/**
 * 【工具】颜色计算 —— 主题引擎的"调色盘生成器"。
 *
 * 为什么需要它：
 *   后台只让用户选"一个"品牌色（如 #4F46E5），但页面要用到 7 个深浅不同的色阶
 *   （tag 背景、hover、边框、按钮加深态…）。如果全靠 CSS 手写，换色就全乱了。
 *   这里用纯函数从主色推导出整套色阶，亮色往白里调、暗色往深底里调。
 *
 * 为什么不用 CSS color-mix()：
 *   color-mix 在暗色主题下"往白里混"会得到发灰的浅紫，放在深底上非常脏；
 *   而且旧浏览器不支持会整条声明失效。JS 算好直接写变量最稳。
 */

/** #RRGGBB / #RGB → [r, g, b] */
export function hexToRgb(hex: string): [number, number, number] {
  let h = (hex || '').trim().replace('#', '')
  if (h.length === 3) h = h.split('').map(c => c + c).join('')
  if (h.length !== 6 || /[^0-9a-fA-F]/.test(h)) return [79, 70, 229]  // 非法值兜底成默认靛蓝
  return [
    parseInt(h.slice(0, 2), 16),
    parseInt(h.slice(2, 4), 16),
    parseInt(h.slice(4, 6), 16)
  ]
}

function toHex(n: number): string {
  const v = Math.max(0, Math.min(255, Math.round(n)))
  return v.toString(16).padStart(2, '0')
}

export function rgbToHex(r: number, g: number, b: number): string {
  return `#${toHex(r)}${toHex(g)}${toHex(b)}`
}

/**
 * 线性混合：t=0 返回 a，t=1 返回 b。
 * 所有"变浅 / 变深 / 半透明"都基于它。
 */
export function mix(a: string, b: string, t: number): string {
  const [r1, g1, b1] = hexToRgb(a)
  const [r2, g2, b2] = hexToRgb(b)
  return rgbToHex(r1 + (r2 - r1) * t, g1 + (g2 - g1) * t, b1 + (b2 - b1) * t)
}

/** 往白色里混（变浅） */
export const tint = (hex: string, t: number) => mix(hex, '#ffffff', t)

/** 往黑色里混（变深） */
export const shade = (hex: string, t: number) => mix(hex, '#000000', t)

/** 转 rgba，用于毛玻璃底色 */
export function rgba(hex: string, alpha: number): string {
  const [r, g, b] = hexToRgb(hex)
  return `rgba(${r}, ${g}, ${b}, ${alpha})`
}

/** 相对亮度（WCAG 公式），用来决定品牌色上的文字该用白还是黑 */
export function luminance(hex: string): number {
  const [r, g, b] = hexToRgb(hex).map(v => {
    const s = v / 255
    return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4)
  }) as [number, number, number]
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

/** 品牌色上的文字色：亮色按钮上用深字更清楚时返回深色 */
export const contrastOn = (hex: string) => (luminance(hex) > 0.62 ? '#101828' : '#ffffff')

/**
 * 生成一整套品牌色阶。
 * @param brand 主色 #RRGGBB
 * @param dark  当前是否暗色主题
 */
export function brandScale(brand: string, dark: boolean): Record<string, string> {
  if (!dark) {
    return {
      '--c-brand': brand,
      '--brand-50': tint(brand, 0.92),
      '--brand-100': tint(brand, 0.85),
      '--brand-200': tint(brand, 0.68),
      '--brand-400': tint(brand, 0.28),
      '--brand-600': shade(brand, 0.18),
      '--brand-700': shade(brand, 0.34),
      '--brand-contrast': contrastOn(brand)
    }
  }
  // 暗色：50/100/200 是"深底上的一层淡色块"，越往后越接近主色
  const base = '#111a29'
  return {
    '--c-brand': mix(brand, '#ffffff', 0.12),   // 暗色下略微提亮，避免在深底上发闷
    '--brand-50': mix(base, brand, 0.16),
    '--brand-100': mix(base, brand, 0.24),
    '--brand-200': mix(base, brand, 0.38),
    '--brand-400': mix(brand, '#ffffff', 0.32),
    '--brand-600': mix(brand, '#ffffff', 0.06),
    '--brand-700': mix(brand, '#ffffff', 0.52),
    '--brand-contrast': contrastOn(mix(brand, '#ffffff', 0.12))
  }
}
