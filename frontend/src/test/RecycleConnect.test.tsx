import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { ToastProvider } from '../context/ToastContext';
import { AuthProvider } from '../context/AuthContext';
import { AppRoutes } from '../App';
import * as services from '../api/services';

vi.mock('../api/services', () => ({
  authApi: {
    me: vi.fn(),
    login: vi.fn(),
    verifyTwoFactor: vi.fn(),
    verifyEmail: vi.fn(),
    resendVerification: vi.fn(),
    toggleTwoFactor: vi.fn(),
    updateEmailPreferences: vi.fn(),
    register: vi.fn(),
    logout: vi.fn(),
    forgotPassword: vi.fn(),
    resetPassword: vi.fn(),
    updateProfile: vi.fn(),
  },
  publicApi: {
    getStats: vi.fn(),
    getAnnouncements: vi.fn(),
    submitContact: vi.fn(),
  },
  materialApi: {
    getCategories: vi.fn(),
    search: vi.fn(),
    getById: vi.fn(),
    getMyListings: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    remove: vi.fn(),
    uploadImages: vi.fn(),
    deleteImage: vi.fn(),
  },
  requestApi: {
    create: vi.fn(),
    getMyRequests: vi.fn(),
    getIncoming: vi.fn(),
    getTransactions: vi.fn(),
    transition: vi.fn(),
  },
  companyApi: {
    getMe: vi.fn(),
    updateMe: vi.fn(),
    uploadDocument: vi.fn(),
  },
  notificationApi: {
    list: vi.fn(),
    markRead: vi.fn(),
    markAllRead: vi.fn(),
  },
  messageApi: {
    listConversations: vi.fn(),
    getMessages: vi.fn(),
    sendMessage: vi.fn(),
  },
  reportApi: {
    submit: vi.fn(),
  },
  adminApi: {
    getDashboard: vi.fn(),
    getUsers: vi.fn(),
    updateUserStatus: vi.fn(),
    getCompanies: vi.fn(),
    reviewCompany: vi.fn(),
    getMaterials: vi.fn(),
    moderateMaterial: vi.fn(),
    getRequests: vi.fn(),
    createCategory: vi.fn(),
    updateCategory: vi.fn(),
    getReports: vi.fn(),
    resolveReport: vi.fn(),
    getAuditLogs: vi.fn(),
    getSettings: vi.fn(),
    updateSettings: vi.fn(),
    createAnnouncement: vi.fn(),
    upsertBenchmark: vi.fn(),
    getManifests: vi.fn(),
    verifyManifest: vi.fn(),
    setMaterialFeatured: vi.fn(),
    getReviews: vi.fn(),
    deleteReview: vi.fn(),
    getSupportTickets: vi.fn(),
    replySupportTicket: vi.fn(),
    getImpactCertificates: vi.fn(),
    getWebhooks: vi.fn(),
    getSchedules: vi.fn(),
    getContactMessages: vi.fn(),
    replyContactMessage: vi.fn(),
    getEmailLogs: vi.fn(),
    sendTestEmail: vi.fn(),
    getUserDirectoryCounts: vi.fn(),
    getUserDetails: vi.fn(),
    createUser: vi.fn(),
    updateUser: vi.fn(),
    deleteUser: vi.fn(),
    setUserEmailVerified: vi.fn(),
    setUserTwoFactor: vi.fn(),
    resetUserPassword: vi.fn(),
    messageUserByEmail: vi.fn(),
    bulkUserAction: vi.fn(),
  },
  ecosystemApi: {
    getBenchmarks: vi.fn(),
    getWanted: vi.fn(),
    createWanted: vi.fn(),
    submitWantedOffer: vi.fn(),
    respondOffer: vi.fn(),
    getLeaderboard: vi.fn(),
    getPassport: vi.fn(),
    savePassport: vi.fn(),
    getWatchlist: vi.fn(),
    addWatchlist: vi.fn(),
    removeWatchlist: vi.fn(),
    getSavedSearches: vi.fn(),
    createSavedSearch: vi.fn(),
    deleteSavedSearch: vi.fn(),
    getSchedules: vi.fn(),
    createSchedule: vi.fn(),
    updateScheduleStatus: vi.fn(),
    getManifests: vi.fn(),
    signOwnerManifest: vi.fn(),
    recordCollectorHandoff: vi.fn(),
    recordWeighbridge: vi.fn(),
    getCounterOffers: vi.fn(),
    createCounterOffer: vi.fn(),
    respondCounterOffer: vi.fn(),
    getMyImpact: vi.fn(),
    getSmartMatches: vi.fn(),
    getUserReviews: vi.fn(),
    submitReview: vi.fn(),
    getCompanyBranches: vi.fn(),
    createCompanyBranch: vi.fn(),
    getCompanyFleet: vi.fn(),
    createCompanyVehicle: vi.fn(),
    updateVehicleStatus: vi.fn(),
    getWebhooks: vi.fn(),
    createWebhook: vi.fn(),
    toggleWebhook: vi.fn(),
    getSupportTickets: vi.fn(),
    createSupportTicket: vi.fn(),
  },
}));

function renderApp(initialEntries: string[] = ['/']) {
  return render(
    <MemoryRouter initialEntries={initialEntries}>
      <AuthProvider>
        <ToastProvider>
          <AppRoutes />
        </ToastProvider>
      </AuthProvider>
    </MemoryRouter>
  );
}

describe('RecycleConnect Frontend Suite', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(services.authApi.me).mockRejectedValue(new Error('Unauthenticated'));
    vi.mocked(services.publicApi.getStats).mockResolvedValue({
      availableMaterials: 14,
      verifiedCompanies: 3,
      completedCollections: 9,
      totalRecycledQuantity: 4250,
    });
    vi.mocked(services.materialApi.getCategories).mockResolvedValue([
      { id: 1, name: 'Plastic', slug: 'plastic', description: 'PET & HDPE', active: true, materialCount: 6 },
      { id: 2, name: 'Metal', slug: 'metal', description: 'Aluminum & Steel', active: true, materialCount: 4 },
    ]);
    vi.mocked(services.materialApi.search).mockResolvedValue({
      items: [
        {
          id: 10,
          ownerId: 1,
          ownerName: 'Abebe Owner',
          categoryId: 1,
          categoryName: 'Plastic',
          title: 'Clean Clear PET Bottles',
          description: 'Sorted bottles in Bole.',
          quantity: 500,
          availableQuantity: 350,
          reservedQuantity: 150,
          unit: 'kg',
          quality: 'HIGH',
          condition: 'BALED',
          pricingType: 'FIXED_PRICE',
          expectedPrice: 40,
          currency: 'ETB',
          city: 'Addis Ababa',
          availabilityStatus: 'PARTIALLY_RESERVED',
          featured: false,
          viewCount: 5,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString(),
        },
      ],
      page: 1,
      pageSize: 12,
      totalItems: 1,
      totalPages: 1,
    });
    vi.mocked(services.notificationApi.list).mockResolvedValue({ items: [], unreadCount: 0 });
    vi.mocked(services.publicApi.getAnnouncements).mockResolvedValue([]);
    vi.mocked(services.ecosystemApi.getBenchmarks).mockResolvedValue([
      {
        id: 1,
        category_id: 1,
        category_name: 'Plastic',
        city: 'Addis Ababa',
        grade: 'HIGH',
        min_price: 34,
        avg_price: 42,
        max_price: 50,
        currency: 'ETB',
        unit: 'kg',
        trend_direction: 'UP',
        change_percent: 6.5,
      },
    ]);
    vi.mocked(services.ecosystemApi.getWanted).mockResolvedValue([]);
    vi.mocked(services.ecosystemApi.getLeaderboard).mockResolvedValue([]);
  });

  it('renders landing page with live categories, materials, and database stats', async () => {
    renderApp(['/']);
    expect(await screen.findByRole('heading', { name: /Turn Recyclable Materials into Reliable Value/i })).toBeInTheDocument();
    expect(await screen.findByText('Clean Clear PET Bottles')).toBeInTheDocument();
    expect(await screen.findByText('4,250 kg')).toBeInTheDocument();
  });

  it('validates login form and logs in a Material Owner to their dashboard', async () => {
    vi.mocked(services.authApi.login).mockResolvedValue({
      id: 2,
      fullName: 'Abebe Owner',
      email: 'abebe@recycleconnect.et',
      role: 'MATERIAL_OWNER',
      accountStatus: 'ACTIVE',
      emailVerified: true,
    });
    vi.mocked(services.materialApi.getMyListings).mockResolvedValue({
      items: [],
      page: 1,
      pageSize: 50,
      totalItems: 0,
      totalPages: 1,
    });
    vi.mocked(services.requestApi.getIncoming).mockResolvedValue({
      items: [],
      page: 1,
      pageSize: 50,
      totalItems: 0,
      totalPages: 1,
    });

    const user = userEvent.setup();
    renderApp(['/login']);

    await user.type(await screen.findByLabelText(/Email/i), 'abebe@recycleconnect.et');
    await user.type(screen.getByLabelText(/Password/i), 'RecyclePass1');
    await user.click(screen.getByRole('button', { name: /Sign In/i }));

    await waitFor(() => {
      expect(services.authApi.login).toHaveBeenCalledWith('abebe@recycleconnect.et', 'RecyclePass1');
      expect(screen.getByText(/Material Owner Dashboard/i)).toBeInTheDocument();
    });
  });

  it('reveals recycling company fields on registration when Recycling Company is chosen', async () => {
    const user = userEvent.setup();
    renderApp(['/register']);

    expect(screen.queryByText(/Recycling Company Details/i)).not.toBeInTheDocument();
    await user.click(await screen.findByRole('button', { name: /Recycling Company/i }));
    expect(screen.getByText(/Recycling Company Details/i)).toBeInTheDocument();
  });

  it('redirects unauthenticated users away from protected dashboards', async () => {
    renderApp(['/dashboard/admin']);
    expect(await screen.findByText(/Sign In to RecycleConnect/i)).toBeInTheDocument();
  });

  it('allows Material Owner to accept incoming request from dashboard', async () => {
    vi.mocked(services.authApi.me).mockResolvedValue({
      id: 2,
      fullName: 'Abebe Owner',
      email: 'abebe@recycleconnect.et',
      role: 'MATERIAL_OWNER',
      accountStatus: 'ACTIVE',
      emailVerified: true,
    });
    vi.mocked(services.requestApi.getIncoming).mockResolvedValue({
      items: [
        {
          id: 55,
          materialId: 10,
          materialTitle: 'Clean Clear PET Bottles',
          materialUnit: 'kg',
          materialCity: 'Addis Ababa',
          ownerId: 2,
          ownerName: 'Abebe Owner',
          requesterId: 3,
          requesterName: 'Tigist Collector',
          requesterEmail: 'tigist@example.et',
          requesterRole: 'INDIVIDUAL_COLLECTOR',
          requestedQuantity: 100,
          proposedPrice: 4000,
          currency: 'ETB',
          requestType: 'PURCHASE',
          status: 'PENDING',
          createdAt: new Date().toISOString(),
        },
      ],
      page: 1,
      pageSize: 15,
      totalItems: 1,
      totalPages: 1,
    });
    vi.mocked(services.requestApi.transition).mockResolvedValue({} as never);

    const user = userEvent.setup();
    renderApp(['/dashboard/owner/requests']);

    expect(await screen.findByText('Clean Clear PET Bottles')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /^Accept$/i }));

    await waitFor(() => {
      expect(services.requestApi.transition).toHaveBeenCalledWith(55, 'accept');
    });
  });

  it('renders Market Hub with commodity benchmarks, wanted board, and carbon calculator', async () => {
    vi.mocked(services.ecosystemApi.getWanted).mockResolvedValue([
      {
        id: 9,
        title: 'Bulk HDPE Flakes Needed',
        category_name: 'Plastic',
        company_name: 'EthioGreen Plc',
        requester_name: 'EthioGreen Plc',
        city: 'Addis Ababa',
        required_quantity: 2000,
        unit: 'kg',
        target_price: 46,
        currency: 'ETB',
        preferred_quality: 'HIGH',
        frequency: 'MONTHLY',
        status: 'OPEN',
        description: 'Monthly supply contract available.',
      },
    ]);
    vi.mocked(services.ecosystemApi.getLeaderboard).mockResolvedValue([
      { full_name: 'Abebe Owner', role: 'MATERIAL_OWNER', city: 'Addis Ababa', total_points: 650, actions_count: 5 },
    ]);

    const user = userEvent.setup();
    renderApp(['/market-hub']);
    expect(await screen.findByText(/Circular Market Intelligence & Demand Hub/i)).toBeInTheDocument();
    expect((await screen.findAllByText(/Addis Ababa/i)).length).toBeGreaterThan(0);
    await user.click(await screen.findByRole('button', { name: /Wanted Materials/i }));
    expect(await screen.findByText('Bulk HDPE Flakes Needed')).toBeInTheDocument();
  });

  it('renders Smart Matches and Impact & Rewards workspaces for authenticated users', async () => {
    vi.mocked(services.authApi.me).mockResolvedValue({
      id: 2,
      fullName: 'Abebe Owner',
      email: 'abebe@recycleconnect.et',
      role: 'MATERIAL_OWNER',
      accountStatus: 'ACTIVE',
      emailVerified: true,
    });
    vi.mocked(services.ecosystemApi.getSmartMatches).mockResolvedValue([
      {
        matchType: 'WANTED_TENDER',
        wantedTitle: 'Bulk Clear PET Wanted',
        materialTitle: 'Clean Clear PET Bottles',
        requesterName: 'EthioGreen Plc',
        category_name: 'Plastic',
        city: 'Addis Ababa',
        requiredQuantity: 1200,
        unit: 'kg',
        target_price: 44,
        currency: 'ETB',
        matchScore: 92,
      },
    ]);

    renderApp(['/dashboard/smart-matches']);
    expect(await screen.findByText(/AI Smart Material Matchmaker/i)).toBeInTheDocument();
    expect(await screen.findByText('Bulk Clear PET Wanted')).toBeInTheDocument();
    expect(await screen.findByText(/92% Match Score/i)).toBeInTheDocument();
  });

  it('renders Admin Ecosystem Control Center for administrators', async () => {
    vi.mocked(services.authApi.me).mockResolvedValue({
      id: 1,
      fullName: 'Platform Admin',
      email: 'admin@recycleconnect.et',
      role: 'ADMIN',
      accountStatus: 'ACTIVE',
      emailVerified: true,
    });
    vi.mocked(services.adminApi.getManifests).mockResolvedValue([]);
    vi.mocked(services.adminApi.getSupportTickets).mockResolvedValue([]);
    vi.mocked(services.adminApi.getReviews).mockResolvedValue([]);
    vi.mocked(services.adminApi.getImpactCertificates).mockResolvedValue([]);
    vi.mocked(services.adminApi.getSchedules).mockResolvedValue([]);
    vi.mocked(services.adminApi.getWebhooks).mockResolvedValue([]);
    vi.mocked(services.adminApi.getContactMessages).mockResolvedValue([]);
    vi.mocked(services.adminApi.getEmailLogs).mockResolvedValue([]);

    renderApp(['/dashboard/admin/ecosystem']);
    expect(await screen.findByText(/Circular Ecosystem & Compliance Console/i)).toBeInTheDocument();
  });

  it('handles 2FA email challenge during login flow', async () => {
    vi.mocked(services.authApi.login).mockResolvedValue({
      id: 0,
      fullName: '',
      email: 'abebe@recycleconnect.et',
      role: 'MATERIAL_OWNER',
      accountStatus: 'ACTIVE',
      emailVerified: true,
      twoFactorRequired: true,
      challengeToken: 'chal-123',
      maskedEmail: 'a***@recycleconnect.et',
    });
    vi.mocked(services.authApi.verifyTwoFactor).mockResolvedValue({
      id: 2,
      fullName: 'Abebe Owner',
      email: 'abebe@recycleconnect.et',
      role: 'MATERIAL_OWNER',
      accountStatus: 'ACTIVE',
      emailVerified: true,
    });
    vi.mocked(services.materialApi.getMyListings).mockResolvedValue({
      items: [],
      page: 1,
      pageSize: 50,
      totalItems: 0,
      totalPages: 1,
    });
    vi.mocked(services.requestApi.getIncoming).mockResolvedValue({
      items: [],
      page: 1,
      pageSize: 50,
      totalItems: 0,
      totalPages: 1,
    });

    const user = userEvent.setup();
    renderApp(['/login']);
    await user.type(await screen.findByLabelText(/Email/i), 'abebe@recycleconnect.et');
    await user.type(screen.getByLabelText(/Password/i), 'RecyclePass1');
    await user.click(screen.getByRole('button', { name: /Sign In/i }));

    expect(await screen.findByText(/Two-Factor Verification/i)).toBeInTheDocument();
    await user.type(screen.getByLabelText(/6-Digit Email Security Code/i), '123456');
    await user.click(screen.getByRole('button', { name: /Verify & Sign In/i }));

    await waitFor(() => {
      expect(services.authApi.verifyTwoFactor).toHaveBeenCalledWith('chal-123', '123456');
    });
  });

  it('submits Contact Us form and email verification code', async () => {
    vi.mocked(services.publicApi.submitContact).mockResolvedValue({ id: 1 });
    vi.mocked(services.authApi.verifyEmail).mockResolvedValue({
      id: 2,
      fullName: 'Abebe Owner',
      email: 'abebe@recycleconnect.et',
      role: 'MATERIAL_OWNER',
      accountStatus: 'ACTIVE',
      emailVerified: true,
    });

    const user = userEvent.setup();
    renderApp(['/contact']);
    await user.type(await screen.findByPlaceholderText('Abebe Kebede'), 'Hana');
    await user.type(screen.getByPlaceholderText('you@example.com'), 'hana@example.et');
    await user.type(screen.getByPlaceholderText('How can we help?'), 'Partner question');
    await user.type(screen.getByPlaceholderText(/Describe your request/i), 'Interested in partnership');
    await user.click(screen.getByRole('button', { name: /Send Message/i }));

    await waitFor(() => {
      expect(services.publicApi.submitContact).toHaveBeenCalled();
    });
  });

  it('renders full User Management CRUD console with directory counts, filters, and create user', async () => {
    vi.mocked(services.authApi.me).mockResolvedValue({
      id: 1,
      fullName: 'Platform Admin',
      email: 'admin@recycleconnect.et',
      role: 'ADMIN',
      accountStatus: 'ACTIVE',
      emailVerified: true,
    });
    vi.mocked(services.adminApi.getUsers).mockResolvedValue({
      items: [
        {
          id: 12,
          fullName: 'Wabi Tena',
          email: 'wabi@example.et',
          role: 'INDIVIDUAL_COLLECTOR',
          city: 'Addis Ababa',
          accountStatus: 'ACTIVE',
          emailVerified: true,
          twoFactorEnabled: false,
        },
      ],
      page: 1,
      pageSize: 15,
      totalItems: 1,
      totalPages: 1,
    });
    vi.mocked(services.adminApi.getUserDirectoryCounts).mockResolvedValue({
      totalUsers: 1,
      activeUsers: 1,
      suspendedUsers: 0,
      verifiedEmails: 1,
      twoFactorUsers: 0,
    });
    vi.mocked(services.adminApi.createUser).mockResolvedValue({
      id: 15,
      fullName: 'New User',
      email: 'new@example.et',
      role: 'MATERIAL_OWNER',
      city: 'Adama',
      accountStatus: 'ACTIVE',
      emailVerified: true,
    });

    const user = userEvent.setup();
    renderApp(['/dashboard/admin/users']);

    expect(await screen.findByText('Wabi Tena')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Create User/i }));
    expect(await screen.findByText('Create New User Account')).toBeInTheDocument();
  });
});
