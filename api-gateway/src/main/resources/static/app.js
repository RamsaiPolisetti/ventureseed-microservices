const state = {
  token: localStorage.getItem('ventureseed.token') || '',
  email: localStorage.getItem('ventureseed.email') || '',
  role: localStorage.getItem('ventureseed.role') || '',
  userId: null,
  campaigns: [],
  authMode: 'login',
  campaignFilter: 'ALL',
  campaignSearch: ''
};

const $ = (selector) => document.querySelector(selector);
const icons = ['☼', '◒', '⌁', '✦', '♧'];

function escapeHtml(value = '') {
  return String(value).replace(/[&<>'"]/g, character => ({'&':'&amp;','<':'&lt;','>':'&gt;',"'":'&#39;','"':'&quot;'}[character]));
}

function userIdFromToken(token) {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(atob(payload).split('').map(character => `%${(`00${character.charCodeAt(0).toString(16)}`).slice(-2)}`).join(''));
    return Number(JSON.parse(json).userId) || null;
  } catch (_) { return null; }
}

function setSession({ token, email, role }) {
  state.token = token; state.email = email; state.role = role;
  state.userId = userIdFromToken(token);
  localStorage.setItem('ventureseed.token', token);
  localStorage.setItem('ventureseed.email', email);
  localStorage.setItem('ventureseed.role', role);
}

function clearSession() {
  state.token = ''; state.email = ''; state.role = ''; state.userId = null;
  ['ventureseed.token','ventureseed.email','ventureseed.role'].forEach(key => localStorage.removeItem(key));
}

async function api(path, options = {}) {
  const headers = { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...(options.headers || {}) };
  if (state.token) headers.Authorization = `Bearer ${state.token}`;
  const response = await fetch(path, { ...options, headers });
  const type = response.headers.get('content-type') || '';
  const body = type.includes('application/json') ? await response.json().catch(() => ({})) : await response.text();
  if (!response.ok) {
    if (response.status === 401 && state.token) { clearSession(); renderSession(); }
    if (type.includes('text/html')) throw new Error(`Service returned HTTP ${response.status}. Please try again shortly.`);
    const message = typeof body === 'object' ? (body.message || body.error || 'The request could not be completed.') : body;
    throw new Error(message || 'The request could not be completed.');
  }
  return body;
}

function showToast(message) {
  const toast = $('#toast'); toast.textContent = message; toast.classList.remove('hidden');
  window.clearTimeout(showToast.timeout); showToast.timeout = window.setTimeout(() => toast.classList.add('hidden'), 3600);
}

function setRegistrationRole(role = 'BACKER') {
  const selectedRole = role === 'CREATOR' ? 'CREATOR' : 'BACKER';
  const roleInput = $('#authForm [name="role"]');
  const roleHint = $('#authRoleHint');
  if (roleInput) roleInput.value = selectedRole;
  document.querySelectorAll('[data-role-choice]').forEach(option => {
    option.classList.toggle('is-selected', option.dataset.roleChoice === selectedRole);
  });
  if (roleHint) {
    roleHint.textContent = selectedRole === 'CREATOR'
      ? 'Create a campaign, set a funding goal, and invite your community to support it.'
      : 'Donate to campaigns and follow the change you help create.';
  }
}

function renderSession() {
  const actions = $('#headerActions'); const dashboard = $('#dashboard'); const dashboardLink = $('#dashboardLink');
  if (!state.token) {
    actions.innerHTML = '<button class="button button-quiet" data-action="login">Sign in</button><button class="button button-dark" data-action="register">Join VentureSeed <span>↗</span></button>';
    dashboard.classList.add('hidden'); dashboardLink.classList.add('hidden'); return;
  }
  actions.innerHTML = `<button class="button button-outline" data-action="dashboard">${escapeHtml(state.email.split('@')[0])} · ${escapeHtml(state.role.toLowerCase())}</button><button class="button button-quiet" data-action="signout">Sign out</button>`;
  dashboard.classList.remove('hidden'); dashboardLink.classList.remove('hidden');
  $('#welcomeTitle').textContent = `Welcome back, ${state.email.split('@')[0]}.`;
  $('#userChip').textContent = `${state.role} · ${state.email}`;
  $('#creatorPanel').classList.toggle('hidden', state.role !== 'CREATOR');
  $('#adminPanel').classList.toggle('hidden', state.role !== 'ADMIN');
  $('#adminContributionList').classList.add('hidden');
  $('#backerPanel').classList.toggle('hidden', state.role !== 'BACKER');
  renderDashboardData();
}

const demoCampaigns = [
  { title: 'Rainwater for Porata Nagar', description: 'Fit rooftop gutters and a storage tank at the village school.', status: 'ACTIVE', currentAmount: 18000, targetAmount: 50000 },
  { title: 'A Library on Wheels', description: 'Bring a weekly book cart to three neighbourhoods in Parvathipuram.', status: 'ACTIVE', currentAmount: 12000, targetAmount: 30000 },
  { title: 'Drip Irrigation for Mango Growers', description: 'Equip a demonstration plot with drip lines for the summer growing season.', status: 'FUNDED', currentAmount: 40000, targetAmount: 40000 },
  { title: 'Solar Lights for Evening Classes', description: 'Provide rechargeable lamps for a community study room.', status: 'FUNDED', currentAmount: 24000, targetAmount: 24000 }
].map(campaign => ({ ...campaign, demo: true }));

function visibleCampaigns() {
  const query = state.campaignSearch.trim().toLowerCase();
  return [...state.campaigns, ...demoCampaigns].filter(campaign => {
    const statusMatch = state.campaignFilter === 'ALL' || campaign.status === state.campaignFilter;
    const text = `${campaign.title || ''} ${campaign.description || ''}`.toLowerCase();
    return statusMatch && (!query || text.includes(query));
  });
}

function displayCampaigns() {
  const grid = $('#campaignGrid');
  if (!state.token) {
    grid.innerHTML = '<div class="empty-card"><div><strong>Sign in to see live campaigns.</strong><p>Explore people and projects already making a difference.</p><button class="button button-dark" data-action="login">Sign in to discover <span>→</span></button></div></div>';
    return;
  }
  const campaigns = visibleCampaigns();
  if (!campaigns.length) {
    grid.innerHTML = '<div class="empty-card"><div><strong>No matching campaigns.</strong><p>Try another search or status filter.</p></div></div>';
    return;
  }
  grid.innerHTML = campaigns.map((campaign, index) => {
    const current = Number(campaign.currentAmount || 0); const target = Number(campaign.targetAmount || 0);
    const percentage = target ? Math.min(100, Math.round(current / target * 100)) : 0;
    const deadline = campaign.deadline ? new Date(`${campaign.deadline}T00:00:00`).toLocaleDateString(undefined, { month:'short', day:'numeric', year:'numeric' }) : 'Open-ended';
    return `<article class="campaign-card"><div class="campaign-art art-${index % 5}"><span>${icons[index % icons.length]}</span></div><div class="campaign-body"><span class="campaign-tag">${escapeHtml(campaign.status || 'ACTIVE')} · ${campaign.demo ? 'Demo campaign' : `Campaign #${campaign.id}`}</span><h3>${escapeHtml(campaign.title)}</h3><p>${escapeHtml(campaign.description)}</p><div class="campaign-info"><div><strong>₹${current.toLocaleString('en-IN')}</strong> <small>of ₹${target.toLocaleString('en-IN')}</small></div><span>${percentage}% funded</span></div><div class="progress-track"><span style="width:${percentage}%"></span></div><div class="campaign-actions">${campaign.demo ? '<small>Illustrative funding</small>' : `<time>Ends ${deadline}</time><button class="mini-button" data-action="contribute" data-id="${campaign.id}" data-title="${escapeHtml(campaign.title)}">Contribute</button>`}</div></div></article>`;
  }).join('');
}

async function loadCampaigns(status = state.campaignFilter) {
  if (!state.token) { displayCampaigns(); return; }
  displayCampaigns();
  const path = status === 'ALL' ? '/api/campaigns' : `/api/campaigns?status=${encodeURIComponent(status)}`;
  try { state.campaigns = await api(path); $('#campaignNotice').classList.add('hidden'); renderDashboardData(); }
  catch (error) { state.campaigns = []; $('#campaignNotice').textContent = 'Live campaigns could not be loaded. Showing demo campaigns.'; $('#campaignNotice').classList.remove('hidden'); }
  displayCampaigns();
}

function setCampaignFilter(filter) {
  state.campaignFilter = filter;
  state.campaignSearch = '';
  $('#campaignSearch').value = '';
  document.querySelectorAll('[data-filter]').forEach(button => button.classList.toggle('is-active', button.dataset.filter === filter));
  loadCampaigns(filter);
}

function renderDashboardData() {
  const metrics = $('#dashboardMetrics');
  const activity = $('#myActivity');
  if (!state.token) { metrics.classList.add('hidden'); activity.classList.add('hidden'); return; }
  metrics.classList.remove('hidden');
  if (state.role === 'CREATOR') {
    const mine = state.campaigns.filter(campaign => Number(campaign.creatorId) === state.userId);
    const raised = mine.reduce((total, campaign) => total + Number(campaign.currentAmount || 0), 0);
    metrics.innerHTML = `<article class="metric-card"><span>My campaigns</span><strong>${mine.length}</strong></article><article class="metric-card"><span>Active campaigns</span><strong>${mine.filter(campaign => campaign.status === 'ACTIVE').length}</strong></article><article class="metric-card"><span>Total raised</span><strong>Rs. ${raised.toLocaleString('en-IN')}</strong></article>`;
    activity.classList.add('hidden');
    return;
  }
  if (state.role === 'BACKER') {
    metrics.innerHTML = `<article class="metric-card"><span>Live campaigns</span><strong>${state.campaigns.filter(campaign => campaign.status === 'ACTIVE').length}</strong></article><article class="metric-card"><span>Funded campaigns</span><strong>${state.campaigns.filter(campaign => campaign.status === 'FUNDED').length}</strong></article><article class="metric-card"><span>My activity</span><strong>Protected</strong></article>`;
    loadMyContributions();
    return;
  }
  metrics.classList.add('hidden'); activity.classList.add('hidden');
}

async function loadMyContributions() {
  const activity = $('#myActivity');
  if (!state.userId) { activity.classList.add('hidden'); return; }
  activity.classList.remove('hidden');
  activity.innerHTML = '<h3>My contribution history</h3><p>Loading your protected contribution records...</p>';
  try {
    const contributions = await api(`/api/contributions/backer/${state.userId}`);
    if (!contributions.length) { activity.innerHTML = '<h3>My contribution history</h3><p>No contributions recorded yet.</p>'; return; }
    activity.innerHTML = `<h3>My contribution history</h3><div class="activity-list">${contributions.map(item => `<article class="activity-card"><div><span>Campaign #${escapeHtml(item.campaignId)}</span><p>${escapeHtml(item.status || 'SUCCESS')} contribution</p></div><strong>Rs. ${Number(item.amount || 0).toLocaleString('en-IN')}</strong></article>`).join('')}</div>`;
  } catch (error) { activity.innerHTML = `<h3>My contribution history</h3><p>${escapeHtml(error.message)}</p>`; }
}

function openAuth(mode = 'login', preferredRole = 'BACKER') {
  state.authMode = mode; const registering = mode === 'register'; const adminLogin = mode === 'admin';
  $('#authEyebrow').textContent = registering ? 'Welcome to VentureSeed' : adminLogin ? 'Administrator access' : 'Welcome back';
  $('#authTitle').textContent = registering ? 'Start your VentureSeed journey' : adminLogin ? 'Sign in as an administrator' : 'Sign in to VentureSeed';
  $('#authDescription').textContent = registering ? 'Create your space, choose your path, and turn a meaningful idea into momentum.' : adminLogin ? 'Use the approved email and password assigned to your administrator account.' : 'Pick up where your ideas and community left off.';
  $('#authStep').textContent = registering ? 'Create your account' : adminLogin ? 'Admin only' : 'Member access';
  $('#registerFields').classList.toggle('hidden', !registering);
  if (registering) setRegistrationRole(preferredRole);
  $('#authSubmit').innerHTML = registering ? 'Create account <span>→</span>' : adminLogin ? 'Secure admin sign in <span>→</span>' : 'Sign in <span>→</span>';
  $('#authSwitch').innerHTML = registering ? 'Already a member? <button data-action="switch-login">Sign in</button>' : adminLogin ? 'Not an administrator? <button data-action="switch-login">Member sign in</button>' : 'New here? <button data-action="switch-register">Create an account</button>';
  $('#authForm [name="password"]').autocomplete = registering ? 'new-password' : 'current-password';
  $('#authError').classList.add('hidden');
  const authModal = $('#authModal');
  if (!authModal.open) authModal.showModal();
  authModal.scrollTop = 0;
  window.requestAnimationFrame(() => $('#authModal').querySelector('input:not([type="hidden"])')?.focus());
}

function openContribution(button) {
  if (!state.token) { openAuth('login'); return; }
  $('#contributionForm').reset(); $('#contributionForm [name="campaignId"]').value = button.dataset.id;
  $('#contributionTitle').textContent = `Back “${button.dataset.title}”`;
  $('#contributionError').classList.add('hidden'); $('#contributeModal').showModal();
}

function setMinimumDeadline() {
  const deadline = $('#campaignForm [name="deadline"]');
  const tomorrow = new Date(); tomorrow.setDate(tomorrow.getDate() + 1); deadline.min = tomorrow.toISOString().slice(0, 10);
}

document.addEventListener('click', event => {
  const roleChoice = event.target.closest('[data-role-choice]');
  if (roleChoice) { setRegistrationRole(roleChoice.dataset.roleChoice); return; }
  const target = event.target.closest('[data-action]'); if (!target) return;
  const action = target.dataset.action;
  if (action === 'login') openAuth('login');
  if (action === 'register') openAuth('register', target.dataset.registerRole || 'BACKER');
  if (action === 'switch-login') openAuth('login');
  if (action === 'switch-register') openAuth('register');
  if (action === 'admin-login') openAuth('admin');
  if (action === 'close-modal') target.closest('dialog').close();
  if (action === 'explore') document.querySelector('#campaigns').scrollIntoView({ behavior:'smooth' });
  if (action === 'refresh') loadCampaigns();
  if (action === 'contribute') openContribution(target);
  if (action === 'create-campaign') { setMinimumDeadline(); $('#campaignError').classList.add('hidden'); $('#campaignModal').showModal(); }
  if (action === 'dashboard') document.querySelector('#dashboard').scrollIntoView({ behavior:'smooth' });
  if (action === 'load-admin-contributions') loadAdminContributions();
  if (action === 'signout') { clearSession(); renderSession(); loadCampaigns(); showToast('You’ve been signed out.'); }
});

$('#authForm').addEventListener('submit', async event => {
  event.preventDefault();
  const submit = $('#authSubmit');
  if (submit.disabled) return;
  const form = new FormData(event.currentTarget);
  const error = $('#authError');
  error.classList.add('hidden');
  const originalLabel = submit.innerHTML;
  const mode = state.authMode;
  submit.disabled = true;
  submit.textContent = mode === 'register' ? 'Creating account…' : 'Signing in…';
  const payload = { email: form.get('email'), password: form.get('password') };
  if (mode === 'register') Object.assign(payload, { name: form.get('name'), role: form.get('role') });
  try {
    const options = { method: 'POST', body: JSON.stringify(payload), signal: AbortSignal.timeout(120000) };
    if (mode === 'register') {
      await api('/api/auth/register', options);
      openAuth('login');
      $('#authDescription').textContent = 'Account created. Sign in with your email and password.';
      return;
    }
    const login = await api('/api/auth/login', options);
    if (mode === 'admin' && login.role !== 'ADMIN') {
      throw new Error('This account does not have administrator access. Use Donor or Creator sign in instead.');
    }
    setSession(login); $('#authModal').close(); renderSession(); loadCampaigns(); showToast(state.authMode === 'admin' ? 'Administrator access granted.' : 'Welcome back to VentureSeed.');
  } catch (exception) {
    error.textContent = exception.name === 'TimeoutError'
      ? (mode === 'register' ? 'Registration timed out. Try signing in to check whether your account was created.' : 'Sign-in timed out. Please try again.')
      : exception.message;
    error.classList.remove('hidden');
    error.scrollIntoView({ block: 'nearest' });
  } finally {
    submit.disabled = false;
    if (state.authMode === mode) submit.innerHTML = originalLabel;
  }
});

$('#authModal').addEventListener('focusin', event => {
  event.target.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
});

$('#campaignForm').addEventListener('submit', async event => {
  event.preventDefault(); const form = new FormData(event.currentTarget); const error = $('#campaignError'); error.classList.add('hidden');
  const payload = Object.fromEntries(form.entries()); payload.targetAmount = Number(payload.targetAmount);
  try { await api('/api/campaigns', { method:'POST', body:JSON.stringify(payload) }); $('#campaignModal').close(); event.currentTarget.reset(); await loadCampaigns(); document.querySelector('#campaigns').scrollIntoView({ behavior:'smooth' }); showToast('Your campaign is live.'); }
  catch (exception) { error.textContent = exception.message; error.classList.remove('hidden'); }
});

$('#contributionForm').addEventListener('submit', async event => {
  event.preventDefault(); const form = new FormData(event.currentTarget); const error = $('#contributionError'); error.classList.add('hidden');
  const payload = { campaignId:Number(form.get('campaignId')), amount:Number(form.get('amount')) };
  try { await api('/api/contributions', { method:'POST', body:JSON.stringify(payload) }); $('#contributeModal').close(); await loadCampaigns(); showToast('Thank you — your contribution has been recorded.'); }
  catch (exception) { error.textContent = exception.message; error.classList.remove('hidden'); }
});

$('#campaignSearch').addEventListener('input', event => {
  state.campaignSearch = event.target.value;
  displayCampaigns();
});

async function loadAdminContributions() {
  const list = $('#adminContributionList');
  list.classList.remove('hidden');
  list.innerHTML = '<p>Loading protected contribution records…</p>';
  try {
    const contributions = await api('/api/contributions');
    if (!Array.isArray(contributions) || !contributions.length) {
      list.innerHTML = '<p>No contributions have been recorded yet.</p>'; return;
    }
    list.innerHTML = contributions.map(contribution => `<article><span>Contribution #${escapeHtml(contribution.id)}</span><strong>₹${Number(contribution.amount || 0).toLocaleString('en-IN')}</strong><p>Campaign #${escapeHtml(contribution.campaignId)} · Backer #${escapeHtml(contribution.backerId)} · ${escapeHtml(contribution.status || 'SUCCESS')}</p></article>`).join('');
  } catch (exception) {
    list.innerHTML = `<p>${escapeHtml(exception.message)}</p>`;
  }
}

$('#year').textContent = new Date().getFullYear();
state.userId = userIdFromToken(state.token);
renderSession(); loadCampaigns();
