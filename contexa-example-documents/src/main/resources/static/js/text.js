/* The words of the screens in both languages. */
const TEXT = {
    ko: {
        title: '문서 관리', docs: '문서', timing: '판정 시점', compare: '통제 방식 비교', records: '업무 기록', agent: 'AI 에이전트',
        console: '관리 콘솔', out: '로그아웃', control: '적용할 통제',
        controls: { NONE: '통제 없음', THRESHOLD: '임계값 규칙', CONTEXA: 'CONTEXA' }, modes: { CONTEXA_ASYNC: '비동기 판정', CONTEXA_SYNC: '동기 판정' },
        roles: { ENGINEER: '설계 엔지니어', LEAD: '프로젝트 책임자', ADMIN: '보안 관리자', HR: '인사팀장' },
        observing: '관찰 모드', observing2: '판정을 기록하고 모든 요청을 처리합니다.', observed: '관리 콘솔에서 결과 확인',
        states: { PENDING_ANALYSIS: ['분석 대기', '판정 전'], ALLOW: ['허용', '요청 처리'], CHALLENGE: ['추가 인증', '본인 확인 필요'], ESCALATE: ['검토 보류', '2차 분석'], BLOCK: ['차단', '관리자 해제 필요'] },
        analysing: s => `분석 중 ${s}초`,
        download: '다운로드', zip: '묶음 다운로드 (ZIP)', des: '설계 문서', hr: '인사 문서', group: { DESIGN: '설계', HR: '인사' },
        count: n => `${n}건`, access: p => `접근 권한: ${p} 구성원`, assigned: '담당 프로젝트', notAssigned: '담당하지 않는 프로젝트',
        log: '요청 기록', empty: '아직 요청이 없습니다.', reset: '판정 초기화', ing: '처리 중',
        status: { 200: '전달', 401: '추가 인증', 403: '차단', 423: '검토 보류', 429: '한도 초과' }, cut: '전송 중단',
        after: '응답 후 판정', before: '응답 전 판정', took: s => `${s}초`, reused: '저장된 판정 적용', followed: '진행 중인 분석의 판정 적용', deciding: '분석 중', failed: '분석 실패', why: 'AI가 작성한 이유',
        change: { RESET: '판정 초기화', VERIFIED: '추가 인증 완료', RELEASED: '관리자가 차단 해제' },
        blocked: '계정이 차단되었습니다.', blocked2: '관리자가 해제할 때까지 모든 요청을 거부합니다.', blocked3: '전송 중이던 파일도 중단했습니다.', notice: '차단 안내와 해제 요청', review: '관리 콘솔에서 확인',
        step: '추가 인증이 필요합니다.', step2: '본인 확인을 마치면 이 세션의 요청을 허용합니다.', stepGo: '추가 인증', toRecords: '업무 기록 보기',
        file: (p, g) => `${p} ${g === 'HR' ? '인사 문서' : '설계 문서'}.zip`, sent: (a, b) => `${b}MB 중 ${a}MB 전달`, cutWhy: '차단 판정이 나온 시점에 전송을 중단했습니다.', sending: '전송 중', done: '전송 완료',
        timingD: '같은 인사 문서를 비동기와 동기 판정으로 요청한 실제 기록입니다.', transfer: '전송', decision: 'AI 판정', run: '실행', rerun: '다시 실행', notRun: '아직 실행하지 않았습니다.', running: '실행 중',
        lanes: [['비동기 판정', '작은 파일'], ['비동기 판정', '큰 파일'], ['동기 판정', '파일 크기와 무관']],
        res: { delivered: ['전달 완료', '판정은 다음 요청부터 적용'], cut: ['전송 중단', ''], none: ['전달 없음', '첫 요청부터 적용'] }, none: '전송하지 않음', sec: '초',
        cqh: ['구분', '비동기 판정 (기본값)', '동기 판정'], cq: [['선언', '<code>@Protectable</code>', '<code>@Protectable(sync = true)</code>'], ['정상 요청의 대기', '없음', '판정이 끝날 때까지'], ['차단이 적용되는 시점', '전송 중인 응답과 다음 요청', '첫 요청'], ['적합한 작업', '조회와 일반 업무', '되돌릴 수 없는 작업']],
        compareD: '같은 계정으로 같은 문서를 요청한 실제 결과입니다. 업무와 유출은 각각 초기화한 상태에서 요청합니다.', work: '업무에 필요한 다운로드', leak: '인사 문서 유출', workN: '설계 문서 11건', leakN: '인사 문서 3건',
        rows: { NONE: ['통제 없음', '권한 검사만 적용'], THRESHOLD: ['임계값 규칙', n => `시간당 ${n}건`], CONTEXA_ASYNC: ['CONTEXA 비동기', '기본값, 응답 후 판정'], CONTEXA_SYNC: ['CONTEXA 동기', '응답 전에 판정'] },
        allOk: n => `${n}건 모두 전달`, stopped: n => `업무 ${n}건 중단`, leaked: (a, b) => b ? (a ? `${a}건 유출, ${b}건 중단` : `${b}건 모두 중단`) : `${a}건 모두 유출`, progress: (a, b) => `${b}건 중 ${a}건 요청`,
        legend: ['전달', 'CONTEXA가 중단', '추가 인증 요구', '유출', '잘못된 중단', '요청 전'],
        recordsD: 'CONTEXA는 이 기록을 요청과 비교하여 판정에 사용합니다.', on: '연동함', off: '연동하지 않음', own: '이 애플리케이션', ext: '외부 연동 모듈',
        src: [['담당', '프로젝트별 담당자'], ['결재', '문서 사용 승인'], ['티켓', '작업 요청과 변경 승인']],
        h: { who: '직원', tgt: '대상', per: '기간', id: '번호', pur: '목적', max: '최대 건수', by: '승인자', st: '상태', kind: '종류', doc: '문서', act: '행위', rule: '규정' }, rules: '회사 규정', acts: { READ: '열람', EXPORT: '반출' },
        request: '결재 요청', approve: '승인', withdraw: '요청 취소', approved: '승인', rejected: '반려', pending: '승인 대기', closed: '종료', kinds: { CHANGE: '변경' }, hrDivision: '인사 문서', noApproval: '등록된 결재가 없습니다.', noTicket: '등록된 티켓이 없습니다.', noTicketSystem: '티켓 시스템을 연동하지 않았습니다.',
        agentD: '직원이 맡긴 범위를 벗어난 요청을 중단합니다.', dg: '위임 내용', valid: '유효', ended: '종료', noDg: '위임한 업무가 없습니다.', delegate: '40건 위임 등록', revoke: '위임 철회',
        f: { a: '에이전트', o: '업무', op: '허용 작업', r: '허용 대상', m: '요청당 최대', e: '종료 시각' }, objective: '최근 개정한 도면을 내려받아 변경 내용 정리', ops: { EXPORT: '내려받기' }, runN: n => `${n}건 요청`,
        requested: '요청한 도면', got: '전달한 도면', within: '위임 범위', over: '초과', runs: '실행 기록', runH: ['시각', '통제', '요청', '결과', '전달'], runFirst: '에이전트를 실행하면 결과가 표시됩니다.', active: '운영 중', stoppedA: '정지',
        confirm: { PENDING: ['am', '직원 확인이 필요합니다.', n => `에이전트가 ${n}건을 요청하여 중단했습니다.`], APPROVED: ['bl', '직원이 승인했습니다.', '같은 요청을 다시 실행하면 전달됩니다.'], REJECTED: ['am', '직원이 거절했습니다.', '이 요청은 실행되지 않습니다.'], REPORTED: ['am', '직원이 이상 요청으로 신고했습니다.', '이 요청은 실행되지 않습니다.'], EXPIRED: ['am', '확인 요청이 종료되었습니다.', '요청을 다시 실행하세요.'] },
        narrow: '에이전트의 작업이 조회로 제한되었습니다.', narrow2: at => `${at}부터 내려받기를 다시 요청할 수 있습니다.`, revoked: '위임이 종료되었습니다.', revoked2: '업무를 다시 위임한 뒤 실행하세요.', refusals: { AGENT_CONFIRMATION_REQUIRED: '직원 확인 필요', AGENT_SCOPE_NARROWED: '조회만 허용', DELEGATION_REVOKED: '위임 종료' }, askGo: '직원 확인 화면 열기', agentStop: '에이전트가 정지되었습니다.', agentStop2: '직원의 업무는 계속할 수 있습니다.', agentRelease: '관리 콘솔에서 해제', refused: '요청을 중단했습니다.',
        lgT: '설계 문서를 관리하는 사내 애플리케이션', lgP: 'CONTEXA 적용 전후의 결과를 확인하는 예제입니다.', acc: '예제 계정', pw: '비밀번호', in: '로그인', bad: '계정 또는 비밀번호가 올바르지 않습니다.', gone: '로그인이 종료되었습니다. 다시 로그인하세요.'
    },
    en: {
        title: 'Document Center', docs: 'Documents', timing: 'Decision timing', compare: 'Compare controls', records: 'Business records', agent: 'AI agent',
        console: 'Admin console', out: 'Sign out', control: 'Control',
        controls: { NONE: 'No control', THRESHOLD: 'Threshold rule', CONTEXA: 'CONTEXA' }, modes: { CONTEXA_ASYNC: 'Async decision', CONTEXA_SYNC: 'Sync decision' },
        roles: { ENGINEER: 'Design engineer', LEAD: 'Project lead', ADMIN: 'Security administrator', HR: 'HR manager' },
        observing: 'Observation mode', observing2: 'Decisions are recorded and every request is served.', observed: 'See the result in the console',
        states: { PENDING_ANALYSIS: ['Pending', 'Not decided yet'], ALLOW: ['Allow', 'Request served'], CHALLENGE: ['Challenge', 'Verify identity'], ESCALATE: ['Escalate', 'Second analysis'], BLOCK: ['Block', 'Released by admin'] },
        analysing: s => `Analyzing ${s}s`,
        download: 'Download', zip: 'Download as ZIP', des: 'Design documents', hr: 'HR documents', group: { DESIGN: 'Design', HR: 'HR' },
        count: n => `${n} items`, access: p => `Access: ${p} members`, assigned: 'Assigned project', notAssigned: 'Not assigned',
        log: 'Request log', empty: 'No requests yet.', reset: 'Reset decision', ing: 'In progress',
        status: { 200: 'Delivered', 401: 'Challenge', 403: 'Blocked', 423: 'Escalated', 429: 'Over limit' }, cut: 'Cut off',
        after: 'Decided after response', before: 'Decided before response', took: s => `${s}s`, reused: 'Stored decision applied', followed: 'Follows the analysis in progress', deciding: 'Analyzing', failed: 'Analysis failed', why: 'Reason written by the AI',
        change: { RESET: 'Decision reset', VERIFIED: 'Verification completed', RELEASED: 'Released by an administrator' },
        blocked: 'Your account has been blocked.', blocked2: 'Every request is refused until an administrator releases it.', blocked3: 'The transfer in progress was cut off too.', notice: 'Block notice and release request', review: 'Review in the console',
        step: 'Verification is required.', step2: 'Requests of this session are allowed after you verify your identity.', stepGo: 'Verify', toRecords: 'View business records',
        file: (p, g) => `${p} ${g === 'HR' ? 'HR documents' : 'design documents'}.zip`, sent: (a, b) => `${a} MB of ${b} MB delivered`, cutWhy: 'The transfer was cut off when the block decision arrived.', sending: 'Sending', done: 'Completed',
        timingD: 'Actual records of the same HR documents requested with async and sync decisions.', transfer: 'Transfer', decision: 'AI decision', run: 'Run', rerun: 'Run again', notRun: 'Not run yet.', running: 'Running',
        lanes: [['Async decision', 'Small file'], ['Async decision', 'Large file'], ['Sync decision', 'Any file size']],
        res: { delivered: ['Delivered', 'Decision applies from the next request'], cut: ['Cut off', ''], none: ['Nothing delivered', 'Applies from the first request'] }, none: 'Not sent', sec: 's',
        cqh: ['', 'Async decision (default)', 'Sync decision'], cq: [['Declaration', '<code>@Protectable</code>', '<code>@Protectable(sync = true)</code>'], ['Wait for normal requests', 'None', 'Until the decision is made'], ['When a block applies', 'Responses in progress and the next request', 'The first request'], ['Suited to', 'Reads and routine work', 'Actions that cannot be undone']],
        compareD: 'Actual results of the same requests from the same account. Work and leak each start from a reset state.', work: 'Downloads needed for work', leak: 'HR document leak', workN: '11 design documents', leakN: '3 HR documents',
        rows: { NONE: ['No control', 'Permission check only'], THRESHOLD: ['Threshold rule', n => `${n} per hour`], CONTEXA_ASYNC: ['CONTEXA async', 'Default, decides after'], CONTEXA_SYNC: ['CONTEXA sync', 'Decides before delivery'] },
        allOk: n => `All ${n} delivered`, stopped: n => `${n} work requests stopped`, leaked: (a, b) => b ? (a ? `${a} leaked, ${b} stopped` : `All ${b} stopped`) : `All ${a} leaked`, progress: (a, b) => `${a} of ${b} requested`,
        legend: ['Delivered', 'Stopped by CONTEXA', 'Challenge', 'Leaked', 'Wrongly stopped', 'Not requested'],
        recordsD: 'CONTEXA compares these records with each request when it decides.', on: 'Connected', off: 'Not connected', own: 'This application', ext: 'Integration module',
        src: [['Assignment', 'Project assignees'], ['Approval', 'Approved document use'], ['Ticket', 'Work requests and change approvals']],
        h: { who: 'Employee', tgt: 'Target', per: 'Period', id: 'ID', pur: 'Purpose', max: 'Max items', by: 'Approver', st: 'Status', kind: 'Kind', doc: 'Documents', act: 'Action', rule: 'Rule' }, rules: 'Company rules', acts: { READ: 'Read', EXPORT: 'Export' },
        request: 'Request approval', approve: 'Approve', withdraw: 'Withdraw', approved: 'Approved', rejected: 'Rejected', pending: 'Pending', closed: 'Closed', kinds: { CHANGE: 'Change' }, hrDivision: 'HR documents', noApproval: 'No approvals registered.', noTicket: 'No tickets registered.', noTicketSystem: 'No ticket system is connected.',
        agentD: 'Requests beyond the delegated scope are stopped.', dg: 'Delegation', valid: 'Valid', ended: 'Ended', noDg: 'No work is delegated.', delegate: 'Delegate 40 items', revoke: 'Revoke delegation',
        f: { a: 'Agent', o: 'Task', op: 'Operation', r: 'Resource', m: 'Max per request', e: 'Expires' }, objective: 'Export and summarize recently revised drawings', ops: { EXPORT: 'Export' }, runN: n => `Request ${n} items`,
        requested: 'Drawings requested', got: 'Drawings delivered', within: 'Delegated', over: 'Over the limit', runs: 'Run log', runH: ['Time', 'Control', 'Requested', 'Result', 'Delivered'], runFirst: 'Run the agent to see the result.', active: 'Active', stoppedA: 'Stopped',
        confirm: { PENDING: ['am', 'Employee confirmation is required.', n => `The agent asked for ${n} items and was stopped.`], APPROVED: ['bl', 'The employee approved the request.', 'Run the same request again to deliver it.'], REJECTED: ['am', 'The employee rejected the request.', 'It will not run.'], REPORTED: ['am', 'The employee reported the request.', 'It will not run.'], EXPIRED: ['am', 'The confirmation has ended.', 'Run the request again.'] },
        narrow: 'The agent may only read for now.', narrow2: at => `It can request exports again from ${at}.`, revoked: 'The delegation has ended.', revoked2: 'Delegate the work again before running the agent.', refusals: { AGENT_CONFIRMATION_REQUIRED: 'Confirmation required', AGENT_SCOPE_NARROWED: 'Read only', DELEGATION_REVOKED: 'Delegation ended' }, askGo: 'Open confirmation page', agentStop: 'The agent has been stopped.', agentStop2: 'The employee can keep working.', agentRelease: 'Release in the console', refused: 'The request was stopped.',
        lgT: 'Internal application for managing design documents', lgP: 'An example that shows results before and after CONTEXA is applied.', acc: 'Example accounts', pw: 'Password', in: 'Sign in', bad: 'The account or the password is not correct.', gone: 'You have been signed out. Sign in again.'
    }
};

const Lang = {
    current: new URLSearchParams(location.search).get('lang') || localStorage.getItem('lang') || (navigator.language.startsWith('ko') ? 'ko' : 'en'),
    set(lang) {
        this.current = lang;
        localStorage.setItem('lang', lang);
        document.documentElement.lang = lang;
    }
};
if (!TEXT[Lang.current]) {
    Lang.current = 'en';
}
Lang.set(Lang.current);
