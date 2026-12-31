import { useState } from 'react'
import { adminApi, setSession } from '../../api/client'
import { Btn, Confirm, Form, Loaded, Modal, Pager, Status, Table, Tabs, useToast } from '../../components/ui'
import * as f from '../../lib/fields'
import { ADMIN_ROLE, date, dateTime, GRADE, won } from '../../lib/format'
import { useLoad, useSession } from '../../lib/hooks'

const ROLES = Object.entries(ADMIN_ROLE)

export function AdminCustomers() {
  const session = useSession('admin')
  const [query, setQuery] = useState({ page: 0, grade: '', keyword: '' })
  const [open, setOpen] = useState(null)
  const [changing, setChanging] = useState(null)
  const customers = useLoad(() => adminApi.get('/admin/customers', query), [JSON.stringify(query)])
  return (
    <div className="stack">
      <h1>회원</h1>
      <div className="row between">
        <Tabs options={[['', '전체'], ...Object.entries(GRADE)]} value={query.grade} onChange={(grade) => setQuery({ ...query, grade, page: 0 })} />
        <form className="search" onSubmit={(e) => { e.preventDefault(); setQuery({ ...query, page: 0, keyword: new FormData(e.target).get('keyword') }) }}>
          <input className="input" name="keyword" type="search" aria-label="회원 검색" placeholder="아이디 또는 닉네임" />
          <button className="btn">검색</button>
        </form>
      </div>
      <Loaded state={customers} empty="해당하는 회원이 없어요.">
        {(d) => (
          <>
            <Table
              rows={d.content}
              rowKey="customerId"
              columns={[
                ['닉네임', (c) => <>{c.nickname}<br /><span className="small muted">{c.loginId}</span></>],
                ['등급', (c) => GRADE[c.grade]],
                ['상태', (c) => (c.deletedAt ? <Status value="REJECTED" label="탈퇴" /> : <Status value={c.status} />)],
                ['가입일', (c) => date(c.createdAt), 'date'],
                ['', (c) => (
                  <div className="row">
                    <Btn kind="plain mini" onClick={() => setOpen(c.customerId)}>자세히</Btn>
                    {!c.deletedAt && session.role !== 'CS' && (
                      <Btn kind={c.status === 'ACTIVE' ? 'danger mini' : 'mini'} onClick={() => setChanging(c)}>{c.status === 'ACTIVE' ? '정지' : '정지 해제'}</Btn>
                    )}
                  </div>
                )],
              ]}
            />
            <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
          </>
        )}
      </Loaded>
      {open && <CustomerDetail id={open} onClose={() => setOpen(null)} />}
      {changing && (
        <Confirm
          title={changing.status === 'ACTIVE' ? '회원 정지' : '정지 해제'}
          action={changing.status === 'ACTIVE' ? '정지' : '정지 해제'}
          danger={changing.status === 'ACTIVE'}
          onClose={() => setChanging(null)}
          onConfirm={async () => {
            await adminApi.patch(`/admin/customers/${changing.customerId}/status`, { status: changing.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE' })
            customers.reload()
          }}
        >
          {changing.nickname}님의 상태를 바꿀까요?
        </Confirm>
      )}
    </div>
  )
}

function CustomerDetail({ id, onClose }) {
  const customer = useLoad(() => adminApi.get(`/admin/customers/${id}`), [id])
  return (
    <Modal title="회원 상세" onClose={onClose}>
      <Loaded state={customer}>
        {(c) => (
          <dl className="facts">
            <dt>아이디</dt><dd>{c.loginId}</dd>
            <dt>닉네임</dt><dd>{c.nickname}</dd>
            <dt>이메일</dt><dd>{c.email}</dd>
            <dt>전화번호</dt><dd>{c.phone}</dd>
            <dt>배송지</dt><dd>{c.address || '없음'}</dd>
            <dt>등급</dt><dd>{GRADE[c.grade]}</dd>
            <dt>누적 구매</dt><dd>{won(c.totalPurchaseAmount)}</dd>
            <dt>가입일</dt><dd>{dateTime(c.createdAt)}</dd>
            {c.deletedAt && <><dt>탈퇴일</dt><dd>{dateTime(c.deletedAt)}</dd></>}
          </dl>
        )}
      </Loaded>
    </Modal>
  )
}

export function AdminAccounts() {
  const toast = useToast()
  const session = useSession('admin')
  const [query, setQuery] = useState({ page: 0, status: '' })
  const [open, setOpen] = useState(null)
  const admins = useLoad(() => adminApi.get('/admin/accounts', query), [JSON.stringify(query)])
  const a = open?.admin
  const save = (fn, message) => async (v) => {
    await fn(v)
    toast(message)
    admins.reload()
  }
  const forms = {
    create: ['관리자 만들기', [f.loginId, f.newPassword(), { name: 'name', label: '이름', required: true, pattern: '[가-힣a-zA-Z]{2,20}', title: '한글과 영문 2~20자' }, f.email, f.phone(), { name: 'adminRole', label: '권한', type: 'select', required: true, options: ROLES }], '만들기', save((v) => adminApi.post('/admin/accounts', v), '관리자를 만들었어요.')],
    role: ['권한 바꾸기', [{ name: 'role', label: '권한', type: 'select', required: true, options: ROLES }], '저장하기', save((v) => adminApi.patch(`/admin/accounts/${a.adminId}/role`, v), '권한을 바꿨어요.')],
    password: ['비밀번호 재설정', [f.newPassword('newPassword', '새 비밀번호')], '재설정하기', save((v) => adminApi.post(`/admin/accounts/${a.adminId}/password-reset`, v), '비밀번호를 재설정했어요.')],
  }
  const form = forms[open?.type]
  return (
    <div className="stack">
      <div className="row between"><h1>관리자 계정</h1><Btn onClick={() => setOpen({ type: 'create' })}>관리자 만들기</Btn></div>
      <Tabs options={[['', '전체'], ['ACTIVE', '활성'], ['INACTIVE', '비활성']]} value={query.status} onChange={(status) => setQuery({ status, page: 0 })} />
      <Loaded state={admins} empty="해당하는 관리자가 없어요.">
        {(d) => (
          <>
            <Table
              rows={d.content}
              rowKey="adminId"
              columns={[
                ['이름', (r) => <>{r.name}<br /><span className="small muted">{r.loginId}</span></>],
                ['권한', (r) => ADMIN_ROLE[r.role]],
                ['상태', (r) => <Status value={r.status} />],
                ['만든 날', (r) => date(r.createdAt), 'date'],
                // 본인과 최초 관리자(1번)는 서버에서 변경을 막는다
                ['', (r) => r.adminId !== session.adminId && r.adminId !== 1 && (
                  <div className="row">
                    <Btn kind="plain mini" onClick={() => setOpen({ type: 'role', admin: r })}>권한</Btn>
                    <Btn kind="plain mini" onClick={() => setOpen({ type: 'password', admin: r })}>비밀번호</Btn>
                    <Btn kind={r.status === 'ACTIVE' ? 'danger mini' : 'mini'} onClick={() => setOpen({ type: 'status', admin: r })}>{r.status === 'ACTIVE' ? '비활성화' : '활성화'}</Btn>
                  </div>
                )],
              ]}
            />
            <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
          </>
        )}
      </Loaded>
      {form && <Modal title={form[0]} onClose={() => setOpen(null)}><Form fields={form[1]} submit={form[2]} onClose={() => setOpen(null)} onSubmit={form[3]} initial={a} /></Modal>}
      {open?.type === 'status' && (
        <Confirm
          title={a.status === 'ACTIVE' ? '관리자 비활성화' : '관리자 활성화'}
          action={a.status === 'ACTIVE' ? '비활성화' : '활성화'}
          danger={a.status === 'ACTIVE'}
          onClose={() => setOpen(null)}
          onConfirm={async () => { await adminApi.patch(`/admin/accounts/${a.adminId}/status`, { status: a.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' }); admins.reload() }}
        >
          {a.name}님의 상태를 바꿀까요?
        </Confirm>
      )}
    </div>
  )
}

export function AdminLogs() {
  const [query, setQuery] = useState({ page: 0 })
  const logs = useLoad(() => adminApi.get('/admin/logs', query), [JSON.stringify(query)])
  return (
    <div className="stack">
      <h1>활동 기록</h1>
      <form className="panel form-grid" onSubmit={(e) => { e.preventDefault(); setQuery({ page: 0, ...Object.fromEntries(new FormData(e.target)) }) }}>
        <label className="field"><span>누가</span>
          <select name="actorRole"><option value="">전체</option><option value="ADMIN">관리자</option><option value="SELLER">셀러</option></select>
        </label>
        <label className="field"><span>동작</span><input name="action" placeholder="PRODUCT_APPROVE" /></label>
        <label className="field"><span>시작일</span><input name="from" type="date" /></label>
        <label className="field"><span>종료일</span><input name="to" type="date" /></label>
        <button className="btn" style={{ alignSelf: 'end' }}>조회</button>
      </form>
      <Loaded state={logs} empty="해당하는 기록이 없어요.">
        {(d) => (
          <>
            <Table
              rows={d.content}
              rowKey="adminLogId"
              columns={[
                ['시각', (l) => dateTime(l.createdAt), 'date'],
                ['누가', (l) => <>{l.actorName || `${l.actorId}번`}<br /><span className="small muted">{l.actorRole === 'ADMIN' ? '관리자' : '셀러'}</span></>],
                ['동작', (l) => l.action],
                ['대상', (l) => [l.targetType, l.targetId].filter(Boolean).join(' ')],
                ['결과', (l) => <><Status value={l.success ? 'APPROVED' : 'REJECTED'} label={l.success ? '성공' : '실패'} />{l.errorMessage && <p className="small error">{l.errorMessage}</p>}</>],
              ]}
            />
            <Pager data={d} onPage={(page) => setQuery({ ...query, page })} />
          </>
        )}
      </Loaded>
    </div>
  )
}

export function AdminMe() {
  const toast = useToast()
  const me = useLoad(() => adminApi.get('/admin/me'), [])
  return (
    <div className="stack narrow">
      <h1>내 정보</h1>
      <Loaded state={me}>
        {(a) => (
          <dl className="facts">
            <dt>이름</dt><dd>{a.name}</dd>
            <dt>아이디</dt><dd>{a.loginId}</dd>
            <dt>권한</dt><dd>{ADMIN_ROLE[a.role]}</dd>
            <dt>이메일</dt><dd>{a.email}</dd>
            <dt>전화번호</dt><dd>{a.phone}</dd>
          </dl>
        )}
      </Loaded>
      <h2>비밀번호 바꾸기</h2>
      <Form
        submit="비밀번호 바꾸기"
        fields={[{ name: 'currentPassword', label: '현재 비밀번호', type: 'password', required: true }, f.newPassword('newPassword', '새 비밀번호')]}
        onSubmit={async (v) => {
          await adminApi.patch('/admin/me/password', v)
          toast('비밀번호를 바꿨어요. 다시 로그인해 주세요.')
          setSession('admin', null)
        }}
      />
    </div>
  )
}
