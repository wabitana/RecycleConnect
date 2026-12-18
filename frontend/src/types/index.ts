export type UserRole =
  | 'MATERIAL_OWNER'
  | 'INDIVIDUAL_COLLECTOR'
  | 'RECYCLING_COMPANY'
  | 'ADMIN';

export type AccountStatus = 'ACTIVE' | 'SUSPENDED' | 'PENDING';

export type VerificationStatus =
  | 'PENDING'
  | 'UNDER_REVIEW'
  | 'VERIFIED'
  | 'REJECTED'
  | 'SUSPENDED';

export type MaterialQuality = 'HIGH' | 'MEDIUM' | 'LOW' | 'INDUSTRIAL_GRADE' | 'MIXED';

export type MaterialCondition =
  | 'CLEAN'
  | 'SORTED'
  | 'UNSORTED'
  | 'BALED'
  | 'SHREDDED'
  | 'RAW'
  | 'DAMAGED';

export type PricingType = 'FIXED_PRICE' | 'NEGOTIABLE' | 'FREE';

export type MaterialAvailability =
  | 'AVAILABLE'
  | 'PARTIALLY_RESERVED'
  | 'RESERVED'
  | 'COMPLETED'
  | 'INACTIVE'
  | 'REMOVED';

export type RequestType = 'PURCHASE' | 'COLLECTION';

export type RequestStatus =
  | 'PENDING'
  | 'ACCEPTED'
  | 'REJECTED'
  | 'READY_FOR_COLLECTION'
  | 'COMPLETED'
  | 'CANCELLED';

export type ReportStatus = 'OPEN' | 'UNDER_REVIEW' | 'RESOLVED' | 'DISMISSED';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  errors?: Record<string, string>;
}

export interface PagedResponse<T> {
  items: T[];
  page: number;
  pageSize: number;
  totalItems: number;
  totalPages: number;
}

export interface User {
  id: number;
  fullName: string;
  email: string;
  role: UserRole;
  phone?: string;
  city?: string;
  region?: string;
  country?: string;
  address?: string;
  bio?: string;
  avatarUrl?: string;
  accountStatus: AccountStatus;
  emailVerified: boolean;
  twoFactorEnabled?: boolean;
  emailNotificationsEnabled?: boolean;
  twoFactorRequired?: boolean;
  challengeToken?: string;
  maskedEmail?: string;
  lastLoginAt?: string;
  createdAt?: string;
  companyId?: number;
  companyName?: string;
  companyVerificationStatus?: VerificationStatus;
  csrfToken?: string;
}

export interface MaterialCategory {
  id: number;
  name: string;
  slug: string;
  description?: string;
  iconName?: string;
  active: boolean;
  materialCount: number;
}

export interface MaterialImage {
  id: number;
  materialId: number;
  originalFilename: string;
  storedFilename: string;
  contentType: string;
  fileSize: number;
  primary: boolean;
  url: string;
}

export interface Material {
  id: number;
  ownerId: number;
  ownerName: string;
  ownerCity?: string;
  categoryId: number;
  categoryName: string;
  title: string;
  description: string;
  quantity: number;
  availableQuantity: number;
  reservedQuantity: number;
  unit: string;
  quality: MaterialQuality;
  condition: MaterialCondition;
  pricingType: PricingType;
  expectedPrice: number;
  currency: string;
  city: string;
  region?: string;
  country?: string;
  addressDetails?: string;
  collectionInstructions?: string;
  availabilityStatus: MaterialAvailability;
  featured: boolean;
  viewCount: number;
  createdAt: string;
  updatedAt: string;
  images?: MaterialImage[];
}

export interface MaterialRequest {
  id: number;
  materialId: number;
  materialTitle: string;
  materialUnit: string;
  materialCity: string;
  ownerId: number;
  ownerName: string;
  requesterId: number;
  requesterName: string;
  requesterEmail: string;
  requesterRole: string;
  companyId?: number;
  companyName?: string;
  requestedQuantity: number;
  proposedPrice: number;
  currency: string;
  requestType: RequestType;
  message?: string;
  ownerNotes?: string;
  status: RequestStatus;
  collectionScheduledAt?: string;
  acceptedAt?: string;
  readyAt?: string;
  completedAt?: string;
  cancelledAt?: string;
  createdAt: string;
  conversationId?: number;
}

export interface TransactionRecord {
  id: number;
  requestId: number;
  materialId: number;
  materialTitle: string;
  ownerId: number;
  ownerName: string;
  collectorId: number;
  collectorName: string;
  companyName?: string;
  quantity: number;
  unit: string;
  agreedPrice: number;
  currency: string;
  transactionStatus: 'RESERVED' | 'READY_FOR_COLLECTION' | 'COMPLETED' | 'CANCELLED';
  notes?: string;
  completedAt?: string;
  createdAt: string;
}

export interface CompanyDocument {
  id: number;
  companyId: number;
  documentType: string;
  originalFilename: string;
  storedFilename: string;
  contentType: string;
  fileSize: number;
  reviewStatus: string;
  createdAt: string;
}

export interface Company {
  id: number;
  userId: number;
  companyName: string;
  registrationNumber: string;
  description?: string;
  businessAddress: string;
  contactEmail: string;
  phoneNumber: string;
  website?: string;
  city: string;
  region?: string;
  country: string;
  representativeName?: string;
  representativeTitle?: string;
  verificationStatus: VerificationStatus;
  rejectionReason?: string;
  verifiedAt?: string;
  createdAt: string;
  documents?: CompanyDocument[];
}

export interface NotificationItem {
  id: number;
  userId: number;
  type: string;
  title: string;
  message: string;
  referenceType?: string;
  referenceId?: number;
  read: boolean;
  createdAt: string;
}

export interface Conversation {
  id: number;
  requestId: number;
  materialId: number;
  materialTitle: string;
  ownerId: number;
  ownerName: string;
  requesterId: number;
  requesterName: string;
  requestStatus: string;
  lastMessageBody?: string;
  unreadCount: number;
  lastMessageAt?: string;
}

export interface MessageItem {
  id: number;
  conversationId: number;
  senderId: number;
  senderName: string;
  body: string;
  read: boolean;
  createdAt: string;
}

export interface ReportItem {
  id: number;
  reporterId: number;
  reporterName: string;
  targetType: string;
  targetId: number;
  reason: string;
  details: string;
  status: ReportStatus;
  resolutionNotes?: string;
  createdAt: string;
}

export interface AuditLogItem {
  id: number;
  actorId?: number;
  actorEmail?: string;
  action: string;
  entityType: string;
  entityId?: number;
  summary: string;
  ipAddress?: string;
  createdAt: string;
}

export interface AdminDashboard {
  totalUsers: number;
  materialOwners: number;
  individualCollectors: number;
  totalCompanies: number;
  verifiedCompanies: number;
  pendingCompanyVerifications: number;
  totalMaterials: number;
  availableMaterials: number;
  pendingRequests: number;
  completedCollections: number;
  totalRecycledQuantity: number;
  materialsByCategory: Array<{ label: string; count: number; totalquantity?: number; totalQuantity?: number }>;
  materialsByLocation: Array<{ label: string; count: number }>;
  monthlyGrowth: Array<{ period?: string; month?: string; userscount?: number; usersCount?: number }>;
  requestsByStatus: Array<{ label: string; count: number }>;
  recentActivity: Array<{ id: number; actoremail?: string; actorEmail?: string; action: string; summary: string; createdat?: string; createdAt?: string }>;
}
