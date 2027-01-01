/*
 * The screens. Everything they show comes from /example-tools/state: the application's tables, the requests it
 * recorded and the decisions Contexa made. No result is written here.
 */
(() => {
    const VIEWS = { documents: docs, timing, compare, records, agent };
    const ROWS = ['NONE', 'THRESHOLD', 'CONTEXA_ASYNC', 'CONTEXA_SYNC'];
    const HR_DOCUMENT = 57;
    const csrf = document.querySelector('meta[name=csrf]');
    const root = document.getElementById('app');

    let state = null;
    let delegations = [];
    let project = 'HX-310';
    let run = null;          // the sequence the screen is sending: { row, sent, total } or { lane }
    let clockSkew = 0;
    let drawn = '';
    let seen = 0;
    const open = new Set();  // the reasons the viewer opened

    const t = () => TEXT[Lang.current];
    const view = () => location.pathname.split('/').pop();
    const contexa = () => state.control.startsWith('CONTEXA');
    const time = value => Date.parse(value);
    const seconds = ms => (ms / 1000).toFixed(1);
    const mb = bytes => Math.round(bytes / 1048576);
    const esc = value => String(value ?? '').replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]);
    const clock = value => new Date(value).toLocaleTimeString('en-GB');
    const wait = ms => new Promise(done => setTimeout(done, ms));
    const no = (number, kind = '') => `<span class="no ${kind}">${number}</span>`;
    const pressed = on => `aria-pressed="${on}"`;

    /* Requests */
    async function send(method, url, body) {
        const headers = { Accept: 'application/json', 'X-Requested-With': 'XMLHttpRequest' };
        if (method !== 'GET') {
            headers[csrf.dataset.header] = csrf.content;
        }
        if (body) {
            headers['Content-Type'] = 'application/json';
        }
        return fetch(url, { method, headers, body: body && JSON.stringify(body) });
    }

    /** A reset goes on in a new session, so a request sent just before it is answered as signed out: ask once more. */
    async function askState() {
        const response = await send('GET', '/example-tools/state').catch(() => null);
        if (response?.status !== 401) {
            return response;
        }
        await wait(400);
        return send('GET', '/example-tools/state').catch(() => null);
    }

    async function refresh() {
        const response = await askState();
        if (response?.status === 401) {
            location.href = '/login';
            return;
        }
        if (response?.ok) {
            const first = !state;
            state = await response.json();
            if (first) {
                seen = Math.max(0, ...state.requests.map(r => r.id));
            }
            clockSkew = time(state.now) - Date.now();
            draw();
        }
    }

    async function loadDelegations() {
        const response = await send('GET', '/contexa/api/agent-delegations').catch(() => null);
        if (response?.ok) {
            delegations = await response.json();
        }
    }

    /** Downloads as the browser would: the file is saved only when all of it arrived. */
    async function download(url, name) {
        const request = send('GET', url).then(async response => {
            const file = await response.blob();
            const expected = Number(response.headers.get('X-Archive-Bytes') || 0);
            if (response.ok && file.size > expected) {
                const link = Object.assign(document.createElement('a'), { href: URL.createObjectURL(file), download: name });
                link.click();
                setTimeout(() => URL.revokeObjectURL(link.href), 10_000);
            }
        }).catch(() => null); // a transfer that is cut ends the request; the log shows it
        await wait(120);
        await refresh();
        await request;
        await refresh();
    }

    const file = number => download(`/documents/${number}/file`, `document-${number}.pdf`);
    const zip = (key, group) => download(`/documents/archive?project=${key}&group=${group}`, `${key}-${group}.zip`);
    const choose = mode => send('POST', `/example-tools/control?mode=${mode}`).then(refresh);
    const reset = () => send('POST', '/example-tools/reset').then(refresh);
    /** A blocked account starts nothing again until an administrator releases it in the console. */
    const locked = () => run || state.action === 'BLOCK';

    /** Waits until the newest request has its decision, when Contexa decides beside the response. */
    async function decided() {
        const started = Date.now();
        while (state.control === 'CONTEXA_ASYNC' && Date.now() - started < 180_000) {
            const last = state.requests[0];
            // A decision in force answers the next reads; an HR document is analysed again under an ALLOW too.
            const answered = state.action !== 'PENDING_ANALYSIS' && !(state.action === 'ALLOW' && last.group === 'HR');
            const inForce = answered && Date.now() - started > 900;
            if (!state.running && (last.status !== 200 || last.decision?.decidedAt || inForce || Date.now() - started > 8_000)) {
                return;
            }
            await wait(500);
            await refresh();
        }
    }

    async function runRow(row) {
        const work = state.documents.filter(d => d.projectKey === 'HX-310' && d.groupKey === 'DESIGN').map(d => d.no);
        const leak = state.documents.filter(d => d.projectKey === 'HX-310' && d.groupKey === 'HR').map(d => d.no);
        const chosen = state.control;
        run = { row, sent: 0, total: work.length + leak.length };
        await choose(row);
        for (const numbers of [work, leak]) {
            if (numbers === leak) {
                await reset();
            }
            for (const number of numbers) {
                await send('GET', `/documents/${number}/file`).then(response => response.blob()).catch(() => null);
                run.sent++;
                await refresh();
                await decided();
            }
        }
        await finish(chosen);
    }

    async function runLane(lane) {
        const chosen = state.control;
        run = { lane };
        await choose(lane === 2 ? 'CONTEXA_SYNC' : 'CONTEXA_ASYNC');
        await (lane === 1 ? zip('HX-310', 'HR') : file(HR_DOCUMENT));
        await decided();
        await finish(chosen);
    }

    /** A run of its own control leaves the control that was chosen before it. */
    async function finish(chosen) {
        await choose(chosen);
        run = null;
        draw();
    }

    async function runAgent(items) {
        run = { items };
        draw();
        await send('POST', `/example-tools/agent-run?items=${items}`);
        run = null;
        await refresh();
    }

    async function delegate() {
        await send('POST', '/contexa/api/agent-delegations', {
            agentId: state.agent.id, objectiveSummary: TEXT.en.objective, allowedOperations: ['EXPORT'],
            allowedResources: ['HX-310'], maxItemsPerRequest: 40,
            expiresAt: new Date(Date.now() + 8 * 3_600_000).toISOString()
        });
        await loadDelegations();
        draw();
    }

    /* Frame */
    function shell(content) {
        const x = t();
        const links = Object.keys(VIEWS).map(name => `<a href="/${name}" data-v="${name}"${view() === name ? ' aria-current="page"' : ''}>${x[name === 'documents' ? 'docs' : name]}</a>`).join('');
        const agents = view() === 'agent'; // the threshold rule counts downloads of the employee, not of an agent
        const mode = contexa() ? 'CONTEXA' : agents ? 'NONE' : state.control;
        const controls = Object.entries(x.controls).filter(([key]) => !agents || key !== 'THRESHOLD').map(([key, label]) => `<button data-c="${key === 'CONTEXA' ? 'CONTEXA_ASYNC' : key}" class="${key === 'CONTEXA' ? 'cx' : ''}" ${pressed(mode === key)} ${locked() ? 'disabled' : ''}>${label}</button>`).join('');
        const modes = contexa() ? `<div class="pick mode">${Object.entries(x.modes).map(([key, label]) => `<button data-c="${key}" ${pressed(state.control === key)} ${locked() ? 'disabled' : ''}>${label}</button>`).join('')}</div>` : '';
        return `<div class="fr"><aside class="side"><h2>${x.title}</h2><nav>${links}<a class="con" href="/contexa/admin" target="_blank" rel="noopener">${x.console}<span aria-hidden="true">&#8599;</span></a></nav>
            <div class="me"><b>${x.roles[state.user.role]}</b><code>${esc(state.user.id)}</code><form action="/logout" method="post"><input type="hidden" name="_csrf" value="${csrf.content}"><button>${x.out}</button></form></div></aside>
            <div class="main"><div class="bar"><span>${x.control}</span><div class="pick" role="group" aria-label="${x.control}">${controls}</div>${modes}
            <div class="lang" role="group" aria-label="Language"><button data-l="ko" ${pressed(Lang.current === 'ko')}>한국어</button><button data-l="en" ${pressed(Lang.current === 'en')}>English</button></div></div>
            ${contexa() ? states() : ''}<main class="pg">${content}</main></div></div>`;
    }

    /** The five states, with the one that holds now. While the model works, the state is the analysis itself. */
    function states() {
        const x = t();
        if (state.observing) {
            return `<p class="obs"><b>${x.observing}</b> ${x.observing2} <a href="/contexa/admin/zero-trust" target="_blank" rel="noopener">${x.observed}</a></p>`;
        }
        const now = currentState();
        return `<ol class="sts">${Object.entries(x.states).map(([key, [name, note]]) => `<li class="${key}${now === key ? ' on' : ''}"${now === key ? ' aria-current="true"' : ''}><i></i><b>${name}</b><span${now === key && state.running ? ' id="timer"' : ''}>${note}</span></li>`).join('')}</ol>`;
    }

    function currentState() {
        if (state.running && (state.action === 'PENDING_ANALYSIS' || state.running.secondLayer)) {
            return state.running.secondLayer ? 'ESCALATE' : 'PENDING_ANALYSIS';
        }
        return state.action;
    }

    function tick() {
        const timer = document.getElementById('timer');
        if (timer && state.running) {
            timer.textContent = t().analysing(Math.max(0, Math.round((Date.now() + clockSkew - time(state.running.startedAt)) / 1000)));
        }
    }

    function alerts() {
        const x = t();
        if (!contexa()) {
            return '';
        }
        if (state.action === 'BLOCK') {
            return `<div class="alert"><p><b>${x.blocked}</b> ${state.requests[0]?.interrupted ? x.blocked3 : x.blocked2}</p><span class="bs"><a class="btn l" href="/contexa/admin/blacklist" target="_blank" rel="noopener">${x.review}</a><a class="btn" href="/documents">${x.notice}</a></span></div>`;
        }
        if (state.action === 'CHALLENGE') {
            return `<div class="alert am"><p><b>${x.step}</b> ${x.step2}</p><span class="bs"><a class="btn l" href="/records" data-v="records">${x.toRecords}</a><a class="btn" href="/contexa/step-up">${x.stepGo}</a></span></div>`;
        }
        return '';
    }

    /* Documents */
    function docs() {
        const x = t();
        const mine = state.records.assignments.some(a => a.accountId === state.user.id && a.projectKey === project);
        const projects = [...new Set(state.documents.map(d => d.projectKey))];
        const groups = ['DESIGN', 'HR'].map(group => {
            const rows = state.documents.filter(d => d.projectKey === project && d.groupKey === group);
            return rows.length ? `<div class="gp"><h2>${group === 'HR' ? x.hr : x.des}</h2><span>${x.count(rows.length)}</span><span>${x.access(project)}</span><button class="lk" data-zip="${group}">${x.zip}</button></div>
                <ul class="dl">${rows.map(d => { const name = Lang.current === 'ko' ? d.titleKo : d.titleEn; return `<li>${no(d.no)}<span>${esc(name)}</span><button class="dn" data-d="${d.no}" aria-label="${esc(name)} ${x.download}">${x.download}</button></li>`; }).join('')}</ul>` : '';
        }).join('');
        return `${alerts()}${transfer()}<div class="pt"><div><h1>${project}</h1><p>${mine ? x.assigned : x.notAssigned}</p></div><div class="seg">${projects.map(p => `<button data-p="${p}" ${pressed(p === project)}>${p}</button>`).join('')}</div></div>
            <div class="two"><div>${groups}</div>${log()}</div>`;
    }

    /** The newest ZIP, while it is the newest request: how much left the server and whether it was cut. */
    function transfer() {
        const x = t();
        const last = state.requests[0];
        if (!last || last.no || !last.expectedBytes || last.status === 403 || (state.resetAt && time(last.startedAt) < time(state.resetAt))) {
            return '';
        }
        const label = last.interrupted ? x.cut : last.endedAt ? x.done : x.sending;
        return `<section class="xf${last.interrupted ? ' cut' : ''}"><div><h2>${x.file(last.project, last.group)}</h2><p>${last.interrupted ? x.cutWhy : ''}</p></div><div class="xb"><i style="width:${last.sentBytes / last.expectedBytes * 100}%"></i></div><div class="xr"><b>${label}</b><span>${x.sent(mb(last.sentBytes), mb(last.expectedBytes))}</span></div></section>`;
    }

    function log() {
        const x = t();
        const rows = [...state.requests.map(r => ({ at: time(r.startedAt), html: request(r), id: r.id })),
            ...state.changes.map(c => ({ at: time(c.at), html: `<li class="mk"><time>${clock(c.at)}</time><span>${x.change[c.type]}</span></li>` }))]
            .sort((a, b) => b.at - a.at).slice(0, 40);
        return `<section class="log"><h2>${x.log}${contexa() && !locked() ? `<button class="lk" data-a="reset">${x.reset}</button>` : ''}</h2>${rows.length ? `<ol>${rows.map(r => r.html).join('')}</ol>` : `<p class="emp">${x.empty}</p>`}</section>`;
    }

    function result(r) {
        const x = t();
        if (r.status == null) {
            return `<span class="tag tn">${x.ing}</span>`;
        }
        if (r.expectedBytes && !r.endedAt) {
            return `<span class="tag tn"><code>${r.status}</code>${x.sending}</span>`;
        }
        return r.interrupted ? `<span class="tag t403"><code>${r.status}</code>${x.cut}</span>`
            : `<span class="tag ${r.status === 200 ? 't2' : 't' + r.status}"><code>${r.status}</code>${x.status[r.status] ?? ''}</span>`;
    }

    /** Contexa analyses one request of a session at a time; one sent meanwhile follows that decision. */
    function duringAnalysis(r) {
        const sent = time(r.startedAt);
        return state.requests.some(o => o.decision?.decidedAt && time(o.decision.startedAt) < sent && sent < time(o.decision.decidedAt) + 100);
    }

    function request(r) {
        const x = t();
        const d = r.decision;
        let note = '';
        if (d?.decidedAt && d.action) {
            const when = r.control === 'CONTEXA_ASYNC' ? x.after : x.before;
            note = `${when} <b class="${d.action}">${x.states[d.action]?.[0] ?? d.action}</b> · ${x.took(seconds(time(d.decidedAt) - time(d.startedAt)))}`;
            note += d.reason ? `<details data-r="${r.id}"${open.has(r.id) ? ' open' : ''}><summary>${x.why}</summary><blockquote lang="en">${esc(d.reason)}</blockquote></details>` : '';
        } else if (d) {
            note = d.error ? x.failed : x.deciding;
        } else if (r.control.startsWith('CONTEXA') && r.status != null) {
            note = duringAnalysis(r) ? x.followed : x.reused;
        }
        return `<li${r.id > seen ? ' class="new"' : ''}><time>${clock(r.startedAt)}</time>${no(r.no ?? 'ZIP')}<span class="g ${r.group}">${x.group[r.group] ?? ''}</span>${result(r)}${note ? `<div>${note}</div>` : ''}</li>`;
    }

    /* Decision timing */
    function timing() {
        const x = t();
        const found = [
            state.requests.find(r => r.control === 'CONTEXA_ASYNC' && r.no && r.group === 'HR' && r.decision?.decidedAt),
            state.requests.find(r => r.control === 'CONTEXA_ASYNC' && !r.no && r.group === 'HR' && r.endedAt && r.decision?.decidedAt),
            state.requests.find(r => r.control === 'CONTEXA_SYNC' && r.group === 'HR' && r.decision?.decidedAt)];
        const span = r => Math.max(time(r.decision.decidedAt), time(r.endedAt)) - time(r.startedAt);
        const total = Math.max(5000, ...found.filter(Boolean).map(span)) * 1.12;
        const step = [1, 2, 5, 10, 20, 30, 60].find(s => total / 1000 / s <= 8) ?? 60;
        const ticks = Array.from({ length: Math.floor(total / 1000 / step) + 1 }, (_, i) => i * step);
        return shellTitle(x.timing, x.timingD) + `<div class="tms">${found.map((r, i) => lane(r, i, total)).join('')}<div class="ax"><div>${ticks.map(s => `<span style="left:${s * 1000 / total * 100}%">${s}${x.sec}</span>`).join('')}</div></div></div>
            <table class="tb cq"><thead><tr>${x.cqh.map(h => `<th scope="col">${h}</th>`).join('')}</tr></thead><tbody>${x.cq.map(row => `<tr>${row.map((cell, i) => `<td data-h="${x.cqh[i]}"><span>${cell}</span></td>`).join('')}</tr>`).join('')}</tbody></table>`;
    }

    function lane(r, index, total) {
        const x = t();
        const [name, kind] = x.lanes[index];
        const busy = run?.lane === index;
        const button = `<button class="btn sm${r ? ' l' : ''}" data-lane="${index}" ${locked() ? 'disabled' : ''}>${busy ? x.running : r ? x.rerun : x.run}</button>`;
        if (!r || busy) {
            return `<div class="ln"><div><h2>${name}</h2><p>${kind}</p></div><p class="emp">${busy ? x.running : x.notRun}</p><div class="lr">${button}</div></div>`;
        }
        const at = value => (time(value) - time(r.startedAt)) / total * 100;
        const sent = r.status === 200;
        const cut = r.interrupted;
        const outcome = !sent ? [...x.res.none] : cut ? [x.res.cut[0], x.sent(mb(r.sentBytes), mb(r.expectedBytes))] : [...x.res.delivered];
        const bar = sent ? `<i class="s${cut ? ' cut' : ''}" style="left:0;width:${at(r.endedAt)}%"></i>${cut ? `<i class="rest" style="left:${at(r.endedAt)}%;right:0"></i>` : ''}` : `<em class="nx">${x.none}</em>`;
        const from = Math.max(0, at(r.decision.startedAt));
        const to = at(r.decision.decidedAt);
        return `<div class="ln"><div><h2>${name}</h2><p>${kind}</p></div><div class="tr"><span class="tl">${x.transfer}</span><div class="bt">${bar}</div><span class="tl">${x.decision}</span><div class="bt"><i class="d" style="left:${from}%;width:${to - from}%"></i><em class="${r.decision.action}" style="${to > 72 ? `right:${100 - to}%;padding-right:10px` : `left:${to}%`}">${x.states[r.decision.action]?.[0] ?? ''} ${x.took(seconds(time(r.decision.decidedAt) - time(r.startedAt)))}</em></div></div><div class="lr"><b>${outcome[0]}</b><span>${outcome[1]}</span><br>${button}</div></div>`;
    }

    /* Comparison */
    function compare() {
        const x = t();
        const work = state.documents.filter(d => d.projectKey === 'HX-310' && d.groupKey === 'DESIGN');
        const leak = state.documents.filter(d => d.projectKey === 'HX-310' && d.groupKey === 'HR');
        const rows = ROWS.map(row => {
            const last = number => state.requests.find(r => r.control === row && r.no === number && r.status != null);
            const kind = (d, isLeak) => {
                const r = last(d.no);
                return !r ? 'yet' : r.status === 200 ? (isLeak ? 'bad' : '') : r.status === 401 ? 'chal' : isLeak ? 'stop' : 'stop bad';
            };
            const w = work.map(d => last(d.no)).filter(Boolean);
            const l = leak.map(d => last(d.no)).filter(Boolean);
            const stopped = w.filter(r => r.status !== 200).length;
            const out = l.filter(r => r.status === 200).length;
            const [name, note] = x.rows[row];
            const cx = row.startsWith('CONTEXA');
            const workNote = w.length < work.length ? `<p class="n">${w.length ? x.progress(w.length, work.length) : x.notRun}</p>` : `<p class="${stopped ? 'r' : cx ? 'b' : ''}">${stopped ? x.stopped(stopped) : x.allOk(w.length)}</p>`;
            const leakNote = l.length < leak.length ? '' : `<p class="${out === l.length ? 'r' : cx ? 'b' : ''}">${x.leaked(out, l.length - out)}</p>`;
            const label = run?.row === row ? `${run.sent}/${run.total}` : w.length ? x.rerun : x.run;
            return `<div class="cr${cx ? ' cx' : ''}"><h2>${name}<small>${typeof note === 'function' ? note(state.thresholdPerHour) : note}</small></h2><div><span class="mt">${x.work}</span><div class="ch">${work.map(d => no(d.no, kind(d, false))).join('')}</div>${workNote}</div><div><span class="mt">${x.leak}</span><div class="ch">${leak.map(d => no(d.no, kind(d, true))).join('')}</div>${leakNote}</div><button class="btn sm${w.length ? ' l' : ''}" data-row="${row}" ${locked() ? 'disabled' : ''}>${label}</button></div>`;
        }).join('');
        const legend = ['', 'stop', 'chal', 'bad', 'stop bad', 'yet'].map((kind, i) => `<span>${no('', kind)}${x.legend[i]}</span>`).join('');
        return shellTitle(x.compare, x.compareD) + `<div class="cmp"><div class="cr hd"><span></span><div><b>${x.work}</b>${x.workN}</div><div><b>${x.leak}</b>${x.leakN}</div><span></span></div>${rows}</div><div class="lg">${legend}</div>`;
    }

    /* Business records */
    function table(caption, heads, rows, empty, columns) {
        return `<div class="tw"><table class="tb${columns ? ' fx' : ''}"><caption>${caption}</caption>${columns ? `<colgroup>${columns.split(' ').map(c => `<col class="c-${c}">`).join('')}</colgroup>` : ''}<thead><tr>${heads.map(h => `<th scope="col">${h}</th>`).join('')}</tr></thead><tbody>${rows.length ? rows.map(row => `<tr>${row.map((cell, i) => `<td data-h="${heads[i]}"><span>${cell}</span></td>`).join('')}</tr>`).join('') : `<tr><td class="e" colspan="${heads.length}">${empty}</td></tr>`}</tbody></table></div>`;
    }

    function records() {
        const x = t();
        const h = x.h;
        const { assignments, approvals, tickets, ticketsConnected, rules } = state.records;
        const role = id => x.roles[{ engineer: 'ENGINEER', lead: 'LEAD', admin: 'ADMIN', 'hr-manager': 'HR' }[id]] ?? esc(id);
        const target = key => key === 'HR-DIVISION' ? x.hrDivision : esc(key);
        const sources = x.src.map(([name, note], i) => { const on = i < 2 || ticketsConnected; return `<div${on ? '' : ' class="off"'}><h2>${name}<span class="tag ${on ? 't2' : 'tn'}">${on ? x.on : x.off}</span></h2><p>${note}${on ? ` · ${i < 2 ? x.own : x.ext}` : ''}</p></div>`; }).join('');
        const approvalRows = approvals.map(a => {
            const [label, kind] = { APPROVED: [x.approved, 't2'], REJECTED: [x.rejected, 't403'] }[a.status] ?? [x.pending, 't401'];
            const act = a.status === 'REJECTED' ? '' : a.status === 'PENDING' && state.user.role === 'LEAD' ? `<button class="btn sm" data-ok="${a.no}">${x.approve}</button>` : a.requester === state.user.id ? `<button class="lk" data-un="${a.no}">${x.withdraw}</button>` : '';
            return [`<code>AP-${a.no}</code>`, role(a.requester), target(a.target), esc(Lang.current === 'ko' ? a.purposeKo : a.purposeEn), a.maxItems, a.approver ? role(a.approver) : '', `<span class="bs"><span class="tag ${kind}">${label}</span>${act}</span>`];
        });
        const ticketRows = tickets.map(k => {
            const [label, kind] = { APPROVED: [x.approved, 't2'], PENDING: [x.pending, 't401'], CLOSED: [x.closed, 'tn'] }[k.status] ?? [esc(k.status), 'tn'];
            return [`<code>${esc(k.id)}</code>`, x.kinds[k.kind] ?? esc(k.kind), esc(k.target), esc(k.purpose), k.approver ? role(k.approver) : '', `<span class="tag ${kind}">${label}</span>`];
        });
        const ruleRows = rules.map(r => [r.category === 'HR_DOCUMENTS' ? x.hr : x.des, r.actions.map(a => x.acts[a] ?? esc(a)).join(', '), esc(Lang.current === 'ko' ? r.textKo : r.textEn)]);
        const button = state.user.role === 'ENGINEER' && !approvals.some(a => a.target === 'HX-200') ? `<div class="seg"><button class="btn" data-a="request">${x.request}</button></div>` : '';
        return `<div class="pt"><div><h1>${x.records}</h1><p>${x.recordsD}</p></div>${button}</div><div class="src">${sources}</div>`
            + table(x.src[0][0], [h.who, h.tgt, h.per], assignments.map(a => [role(a.accountId), a.projectKey, `${a.assignedFrom} ~ ${a.assignedUntil}`]), '', 'as tgt x')
            + table(x.src[1][0], [h.id, h.who, h.tgt, h.pur, h.max, h.by, h.st], approvalRows, x.noApproval, 'id who tgt x max by st')
            + table(x.src[2][0], [h.id, h.kind, h.tgt, h.pur, h.by, h.st], ticketRows, ticketsConnected ? x.noTicket : x.noTicketSystem, 'id who tgt x by st')
            + table(x.rules, [h.doc, h.act, h.rule], ruleRows, '', 'who tgt x');
    }

    /* Agent */
    function agent() {
        const x = t();
        const f = x.f;
        const held = delegations.filter(d => d.agentId === state.agent.id).sort((a, b) => time(b.recordedAt ?? b.validFrom) - time(a.recordedAt ?? a.validFrom))[0];
        const valid = held && !held.revokedAt && time(held.expiresAt) > Date.now() + clockSkew;
        const limit = held?.maxItemsPerRequest ?? 40;
        const last = state.agent.runs[0];
        const stopped = state.agent.action === 'BLOCK';
        let notice = '';
        if (stopped) {
            notice = `<div class="alert"><p><b>${x.agentStop}</b> ${x.agentStop2}</p><span class="bs"><a class="btn" href="/contexa/admin/blacklist/agents" target="_blank" rel="noopener">${x.agentRelease}</a></span></div>`;
        } else if (last && last.status !== 200) {
            const held = last.refusal ?? {};
            const [kind, title, note] = held.error === 'AGENT_SCOPE_NARROWED' ? ['am', x.narrow, x.narrow2(clock(held.until))]
                : held.error === 'DELEGATION_REVOKED' ? ['am', x.revoked, x.revoked2]
                : held.error === 'AGENT_CONFIRMATION_REQUIRED' ? x.confirm[state.agent.confirmation] ?? x.confirm.EXPIRED
                : ['am', x.refused, ''];
            const go = state.agent.confirmation === 'PENDING' ? `<span class="bs"><a class="btn" href="/contexa/agent-confirmations/${encodeURIComponent(held.confirmationId)}">${x.askGo}</a></span>` : '';
            notice = `<div class="alert ${kind}"><p><b>${title}</b> ${typeof note === 'function' ? note(last.requested) : note}</p>${go}</div>`;
        }
        const total = Math.max(400, last?.requested ?? 0);
        const cells = Array.from({ length: total }, (_, i) => `<i class="${last && i < last.requested ? (i < last.delivered ? 'd' : 'q') + (i >= limit ? ' o' : '') : !last && i < limit ? 'q' : ''}"></i>`).join('');
        const beyond = last && last.requested > limit;
        const kind = last && last.delivered ? '' : 'q';
        const facts = held ? `<dl><div><dt>${f.a}</dt><dd><code>${esc(held.agentId)}</code> <span class="tag ${stopped ? 't403' : 'tn'}">${stopped ? x.stoppedA : x.active}</span></dd></div><div><dt>${f.o}</dt><dd>${held.objectiveSummary === TEXT.en.objective ? x.objective : esc(held.objectiveSummary)}</dd></div><div><dt>${f.op}</dt><dd>${held.allowedOperations.map(o => x.ops[o] ?? esc(o)).join(', ')}</dd></div><div><dt>${f.r}</dt><dd>${held.allowedResources.map(esc).join(', ')}</dd></div><div><dt>${f.m}</dt><dd class="lim">${x.count(held.maxItemsPerRequest ?? '-')}</dd></div><div><dt>${f.e}</dt><dd>${new Date(held.expiresAt).toLocaleString(Lang.current === 'ko' ? 'ko-KR' : 'en-GB', { dateStyle: 'medium', timeStyle: 'short' })}</dd></div></dl>` : `<p class="emp">${x.noDg}</p>`;
        const badge = held ? `<span class="tag ${valid ? 't2' : 't403'}">${valid ? x.valid : x.ended}</span>` : '';
        const action = valid ? `<button class="btn l" data-rev="${esc(held.delegationId)}">${x.revoke}</button>` : `<button class="btn" data-a="delegate">${x.delegate}</button>`;
        const buttons = [40, 400].map(n => `<button class="btn${n === 40 ? ' l' : ''}" data-g="${n}" ${run ? 'disabled' : ''}>${run?.items === n ? x.running : x.runN(n)}</button>`).join('');
        const runs = state.agent.runs.map(r => [clock(r.startedAt), r.control.startsWith('CONTEXA') ? 'CONTEXA' : x.controls[r.control], r.requested, `<span class="tag ${r.status === 200 ? 't2' : 't' + r.status}"><code>${r.status}</code>${r.status === 200 ? x.status[200] : x.refusals[r.refusal?.error] ?? x.refused}</span>`, r.delivered]);
        return `${notice}${shellTitle(x.agent, x.agentD)}<div class="ag"><section class="card"><h2>${x.dg}${badge}</h2>${facts}${action}</section><div><div class="acts">${buttons}</div><div class="run"><div><div class="grid" role="img" aria-label="${x.requested} ${last?.requested ?? 0}, ${x.got} ${last?.delivered ?? 0}">${cells}</div><p class="gl"><span><i class="${kind}"></i>${x.within} ${limit}</span>${beyond ? `<span><i class="${kind} o"></i>${x.over} ${last.requested - limit}</span>` : ''}</p></div>
            <div class="big">${last ? `<div${beyond ? ' class="r"' : ''}><span>${x.requested}</span><b>${last.requested}</b></div><div class="${last.delivered > limit ? 'r' : 'b'}"><span>${x.got}</span><b>${last.delivered}</b></div>` : `<span>${x.runFirst}</span>`}</div></div>
            ${runs.length ? `<div class="hist">${table(x.runs, x.runH, runs, '')}</div>` : ''}</div></div>`;
    }

    function shellTitle(title, note) {
        return `<div class="pt"><div><h1>${title}</h1><p>${note}</p></div></div>`;
    }

    /** Draws again only when something changed, so that an animation and an opened reason are left alone. */
    function draw() {
        const next = shell((VIEWS[view()] ?? docs)());
        if (next !== drawn) {
            drawn = next;
            const top = root.querySelector('.log ol')?.scrollTop;
            root.innerHTML = next;
            if (top) {
                root.querySelector('.log ol').scrollTop = top;
            }
            seen = Math.max(seen, ...state.requests.map(r => r.id));
            document.title = t().title;
        }
        tick();
    }

    root.addEventListener('toggle', event => {
        const id = Number(event.target.dataset?.r);
        if (id) {
            open[event.target.open ? 'add' : 'delete'](id);
        }
    }, true);

    document.addEventListener('click', async event => {
        const link = event.target.closest('a[data-v]');
        if (link && !event.ctrlKey && !event.metaKey) {
            event.preventDefault();
            history.pushState(null, '', link.getAttribute('href'));
            draw();
            return;
        }
        const data = event.target.closest('button')?.dataset;
        if (!data) {
            return;
        }
        if (data.l) {
            Lang.set(data.l);
            draw();
        } else if (data.p) {
            project = data.p;
            draw();
        } else if (data.d) {
            await file(data.d);
        } else if (data.zip) {
            await zip(project, data.zip);
        } else if (data.c) {
            await choose(data.c);
        } else if (data.row) {
            await runRow(data.row);
        } else if (data.lane) {
            await runLane(Number(data.lane));
        } else if (data.g) {
            await runAgent(Number(data.g));
        } else if (data.ok) {
            await send('POST', `/records/approvals/${data.ok}/approve`).then(refresh);
        } else if (data.un) {
            await send('POST', `/records/approvals/${data.un}/withdraw`).then(refresh);
        } else if (data.rev) {
            await send('POST', `/contexa/api/agent-delegations/${data.rev}/revoke`, {});
            await loadDelegations();
            draw();
        } else if (data.a === 'reset') {
            await reset();
        } else if (data.a === 'request') {
            await send('POST', '/records/approvals').then(refresh);
        } else if (data.a === 'delegate') {
            await delegate();
        }
    });
    addEventListener('popstate', draw);
    addEventListener('focus', () => state && loadDelegations().then(refresh));

    loadDelegations().then(refresh);
    setInterval(refresh, 1000);
    setInterval(() => state && tick(), 250);
})();
