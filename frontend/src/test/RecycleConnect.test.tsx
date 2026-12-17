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
    register: vi.fn(),
    logout: vi.fn(),
    forgotPassword: vi.fn(),
    resetPassword: vi.fn(),
    updateProfile: vi.fn(),
  },
  publicApi: {
    getStats: vi.fn(),
    getAnnouncements: vi.fn(),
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
});
