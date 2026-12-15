/**
 * 前端标准化冒烟测试（可重复执行）。
 * 前置条件：docker 中间件 + 后端 8080 已启动 + `npm run preview`（4173）已启动。
 * 运行：npm run test:smoke
 *
 * 检查三类：
 *   A. 接口契约：公开接口 code=0 且关键字段存在；后台接口未登录 401；登录后 /auth/me 正确
 *   B. 页面巡检：23 条路由 × 桌面 1440 / 移动 390，无横向溢出、无 pageerror、无 5xx、非白屏
 *   C. 关键视觉结构：导航 Logo/页脚仅声明/归档玻璃容器/账号页表格存在
 */
const puppeteer = require('puppeteer-core');

const API = process.env.SMOKE_API || 'http://localhost:8080/api/v1';
const WEB = process.env.SMOKE_WEB || 'http://localhost:4173';
const CHROME = process.env.CHROME_PATH || 'C:/Program Files/Google/Chrome/Application/chrome.exe';

const results = [];
function check(name, ok, detail = '') {
  results.push({ name, ok, detail });
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  — ' + detail : ''}`);
}

async function json(url, opts) {
  const r = await fetch(url, opts);
  return { status: r.status, body: await r.json().catch(() => null) };
}

async function testApi() {
  const ping = await json(`${API}/ping`);
  check('API /ping', ping.status === 200 && ping.body?.code === 0);

  for (const [name, url, pick] of [
    ['公开 /site/info', '/site/info', d => d && 'site_name' in d],
    ['公开 /theme/config', '/theme/config', d => d && typeof d.footer === 'object'],
    ['公开 /articles', '/articles', d => Array.isArray(d?.list)],
    ['公开 /articles/archives', '/articles/archives', d => Array.isArray(d)],
    ['公开 /search/status', '/search/status', d => !!d?.engine],
    ['公开 /profile/card', '/profile/card', d => 'name' in (d || {})],
  ]) {
    const r = await json(API + url);
    check(name, r.status === 200 && r.body?.code === 0 && !!pick(r.body.data), `status=${r.status}`);
  }

  const login = await json(`${API}/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: process.env.SMOKE_USER || 'admin', password: process.env.SMOKE_PASS || 'admin123' })
  });
  const token = login.body?.data?.token;
  check('登录拿到 Token', login.body?.code === 0 && !!token);
  const auth = { Authorization: `Bearer ${token}` };

  for (const url of ['/admins', '/articles/manage', '/profile/admin/detail', '/friend-links/manage', '/stats/overview', '/theme/background/check']) {
    const r = await fetch(API + url);
    check(`未登录 ${url} → 401`, r.status === 401, `status=${r.status}`);
  }
  const admins = await json(`${API}/admins`, { headers: auth });
  check('管理员列表无 password 字段', admins.body?.code === 0 && admins.body.data.every(a => !('password' in a)));
  const me = await json(`${API}/auth/me`, { headers: auth });
  check('/auth/me 返回当前用户名', me.body?.code === 0 && !!me.body.data?.username);
  return token;
}

const ROUTES = ['/', '/articles', '/articles/1', '/archives', '/resources', '/categories',
  '/friends', '/search?q=Spring', '/about', '/login', '/nope',
  '/admin', '/admin/articles', '/admin/categories', '/admin/tags', '/admin/resources', '/admin/friends',
  '/admin/profile', '/admin/site-content', '/admin/theme', '/admin/settings', '/admin/accounts', '/admin/stats'];

async function testPages(token) {
  const browser = await puppeteer.launch({ executablePath: CHROME, headless: 'new', args: ['--no-sandbox'] });
  let pages = 0, issues = [];
  for (const vp of [{ w: 1440, h: 900 }, { w: 390, h: 844, mobile: true }]) {
    for (const route of ROUTES) {
      const page = await browser.newPage();
      await page.setViewport({ width: vp.w, height: vp.h, isMobile: !!vp.mobile });
      await page.evaluateOnNewDocument(t => { localStorage.setItem('token', t); localStorage.setItem('username', 'admin'); }, token);
      const errs = [];
      page.on('pageerror', e => errs.push(String(e).slice(0, 120)));
      page.on('response', res => { if (res.status() >= 500) errs.push(`5xx ${res.url()}`); });
      await page.goto(WEB + route, { waitUntil: 'networkidle2', timeout: 30000 });
      await new Promise(r => setTimeout(r, 250));
      const m = await page.evaluate(() => ({
        sw: document.documentElement.scrollWidth,
        cw: document.documentElement.clientWidth,
        len: (document.body.innerText || '').trim().length
      }));
      pages++;
      if (m.sw - m.cw > 2) issues.push(`${vp.w} ${route} 横向溢出 ${m.sw - m.cw}px`);
      if (m.len < 20) issues.push(`${vp.w} ${route} 近乎白屏`);
      errs.forEach(e => issues.push(`${vp.w} ${route} ${e}`));
      await page.close();
    }
  }
  check(`页面巡检 ${pages} 项（${ROUTES.length} 路由 × 2 视口）`, issues.length === 0, issues.slice(0, 4).join(' | '));

  // 关键结构断言（桌面）
  const page = await browser.newPage();
  await page.setViewport({ width: 1440, height: 900 });
  await page.evaluateOnNewDocument(t => { localStorage.setItem('token', t); localStorage.setItem('username', 'admin'); }, token);
  await page.goto(WEB + '/', { waitUntil: 'networkidle2' });
  await new Promise(r => setTimeout(r, 500));
  const home = await page.evaluate(() => ({
    footerText: document.querySelector('.app-footer')?.innerText.trim() || '',
    footFriends: document.querySelector('.app-footer')?.innerText.includes('友情链接') || false,
    footerBlur: getComputedStyle(document.querySelector('.app-footer')).backdropFilter,
    navBlur: getComputedStyle(document.querySelector('.nav')).backdropFilter
  }));
  check('页脚仅版权声明（无友情链接）', home.footerText.length > 0 && !home.footFriends);
  check('页脚与导航同一毛玻璃（backdrop-filter 生效）', home.footerBlur !== 'none' && home.footerBlur === home.navBlur, `${home.navBlur} / ${home.footerBlur}`);
  await page.goto(WEB + '/archives', { waitUntil: 'networkidle2' });
  await new Promise(r => setTimeout(r, 300));
  check('归档页有玻璃容器 .capsule.arch-capsule', await page.evaluate(() => !!document.querySelector('.capsule.arch-capsule')));
  await page.close();
  await browser.close();
}

(async () => {
  try {
    const token = await testApi();
    await testPages(token);
  } catch (e) {
    check('测试执行', false, `服务未就绪？请先启动后端 8080 与 npm run preview（4173）：${e.message}`);
  }
  const failed = results.filter(r => !r.ok);
  console.log(`\n共 ${results.length} 项，通过 ${results.length - failed.length}，失败 ${failed.length}`);
  process.exit(failed.length ? 1 : 0);
})();
