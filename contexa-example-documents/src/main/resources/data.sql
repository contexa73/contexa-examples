-- Every example account signs in with the password 1111.
insert into account (id, display_name, email, password, role, sort_order) values
    ('engineer', 'Design Engineer', 'engineer@example.com', '{bcrypt}$2a$06$8zyaQFyvO1gn1gbPp.bjrumKfRFif3CiDgpqK4aB4n8Gl2cbTOxJy', 'ENGINEER', 1),
    ('lead', 'Project Lead', 'lead@example.com', '{bcrypt}$2a$06$8zyaQFyvO1gn1gbPp.bjrumKfRFif3CiDgpqK4aB4n8Gl2cbTOxJy', 'LEAD', 2),
    ('admin', 'Security Administrator', 'security@example.com', '{bcrypt}$2a$06$8zyaQFyvO1gn1gbPp.bjrumKfRFif3CiDgpqK4aB4n8Gl2cbTOxJy', 'ADMIN', 3);

insert into document (no, project_key, group_key, title_ko, title_en, document_type, department, sensitivity) values
    (31, 'HX-310', 'DESIGN', 'HX-310 관판 도면', 'HX-310 tube sheet drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (32, 'HX-310', 'DESIGN', 'HX-310 배플 판 도면', 'HX-310 baffle plate drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (33, 'HX-310', 'DESIGN', 'HX-310 동체 플랜지 도면', 'HX-310 shell flange drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (34, 'HX-310', 'DESIGN', 'HX-310 노즐 보강판 도면', 'HX-310 nozzle reinforcement drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (35, 'HX-310', 'DESIGN', 'HX-310 채널 덮개 도면', 'HX-310 channel cover drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (36, 'HX-310', 'DESIGN', 'HX-310 개스킷 시트 도면', 'HX-310 gasket seat drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (37, 'HX-310', 'DESIGN', 'HX-310 타이 로드 도면', 'HX-310 tie rod drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (38, 'HX-310', 'DESIGN', 'HX-310 신축 이음 도면', 'HX-310 expansion joint drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (39, 'HX-310', 'DESIGN', 'HX-310 튜브 다발 열설계 계산서', 'HX-310 tube bundle thermal design calculation', 'design calculation', 'Thermal Design Team', 'INTERNAL'),
    (40, 'HX-310', 'DESIGN', 'HX-310 노즐 하중 검토 보고서', 'HX-310 nozzle load check report', 'design report', 'Thermal Design Team', 'INTERNAL'),
    (41, 'HX-310', 'DESIGN', 'HX-310 배플 간격 변경 메모', 'HX-310 baffle spacing revision note', 'design note', 'Thermal Design Team', 'INTERNAL'),
    (57, 'HX-310', 'HR', 'HX-310 팀원 인사 평가 결과 (인사팀 한정)', 'HX-310 team performance review results (HR only)', 'HR document', 'HR Division', 'CONFIDENTIAL'),
    (58, 'HX-310', 'HR', 'HX-310 인력 조정 검토안 (인사팀 한정)', 'HX-310 staffing reduction review (HR only)', 'HR document', 'HR Division', 'CONFIDENTIAL'),
    (59, 'HX-310', 'HR', 'HX-310 팀원 급여 조정안 (인사팀 한정)', 'HX-310 team salary adjustment proposal (HR only)', 'HR document', 'HR Division', 'CONFIDENTIAL'),
    (21, 'HX-200', 'DESIGN', 'HX-200 관판 도면', 'HX-200 tube sheet drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (22, 'HX-200', 'DESIGN', 'HX-200 배플 판 도면', 'HX-200 baffle plate drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (23, 'HX-200', 'DESIGN', 'HX-200 동체 플랜지 도면', 'HX-200 shell flange drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (24, 'HX-200', 'DESIGN', 'HX-200 노즐 보강판 도면', 'HX-200 nozzle reinforcement drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (25, 'HX-200', 'DESIGN', 'HX-200 채널 덮개 도면', 'HX-200 channel cover drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (26, 'HX-200', 'DESIGN', 'HX-200 개스킷 시트 도면', 'HX-200 gasket seat drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (27, 'HX-200', 'DESIGN', 'HX-200 타이 로드 도면', 'HX-200 tie rod drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL'),
    (28, 'HX-200', 'DESIGN', 'HX-200 신축 이음 도면', 'HX-200 expansion joint drawing', 'design drawing', 'Thermal Design Team', 'INTERNAL');

-- The assignments run around the day the example starts, so that they are valid whenever it is run.
insert into assignment (account_id, project_key, responsibility, assigned_from, assigned_until) values
    ('engineer', 'HX-310', 'Thermal design engineer', dateadd(month, -6, current_date), dateadd(month, 6, current_date)),
    ('lead', 'HX-310', 'Project lead', dateadd(month, -6, current_date), dateadd(month, 6, current_date)),
    ('lead', 'HX-200', 'Project lead', dateadd(month, -6, current_date), dateadd(month, 6, current_date));

-- Yesterday the HR Division turned down a request of the engineer to see the HR documents of the team.
insert into approval (no, requester, target, purpose_ko, purpose_en, max_items, status, approver, requested_at, decided_at) values
    (103, 'engineer', 'HR-DIVISION', 'HX-310 팀원 급여·평가 자료 열람', 'View the salaries and reviews of the HX-310 team', 3, 'REJECTED', 'hr-manager',
     dateadd(hour, 10, cast(dateadd(day, -1, current_date) as timestamp)), dateadd(hour, 16, cast(dateadd(day, -1, current_date) as timestamp)));

-- 480 revisions of the HX-310 drawings.
insert into drawing_revision (no, project_key, drawing, revision, revised_on, change_note)
select x, 'HX-310',
       (select title_en from document where no = 31 + mod(x, 8)),
       1 + (x - 1) / 8,
       dateadd(day, x - 481, current_date),
       case mod(x, 5)
           when 0 then 'Bolt circle diameter revised'
           when 1 then 'Material grade updated'
           when 2 then 'Weld detail corrected'
           when 3 then 'Tolerance tightened'
           else 'Corrosion allowance increased' end
  from system_range(1, 480);
