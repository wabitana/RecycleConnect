import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  BellPlus,
  Filter,
  GitCompare,
  LayoutGrid,
  List,
  MapPin,
  Search,
  X,
} from 'lucide-react';
import { ecosystemApi, materialApi } from '../../api/services';
import { extractApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import type { Material, MaterialCategory, PagedResponse } from '../../types';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { MaterialCard } from '../../components/materials/MaterialCard';
import { EmptyState, ErrorState, LoadingSpinner, Modal, Pagination, StatusBadge } from '../../components/common/UI';

const QUICK_CITIES = ['Addis Ababa', 'Adama', 'Hawassa', 'Bahir Dar', 'Dire Dawa', 'Mekelle'];

const FX_RATES: Record<string, { factor: number; label: string }> = {
  ETB: { factor: 1, label: 'ETB' },
  USD: { factor: 0.008, label: 'USD (est.)' },
  EUR: { factor: 0.0074, label: 'EUR (est.)' },
};

export const BrowseMaterialsPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const [categories, setCategories] = useState<MaterialCategory[]>([]);
  const [data, setData] = useState<PagedResponse<Material> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [search, setSearch] = useState(searchParams.get('search') || '');
  const [categoryId, setCategoryId] = useState(searchParams.get('categoryId') || '');
  const [city, setCity] = useState(searchParams.get('city') || '');
  const [minPrice, setMinPrice] = useState(searchParams.get('minPrice') || '');
  const [maxPrice, setMaxPrice] = useState(searchParams.get('maxPrice') || '');
  const [minQuantity, setMinQuantity] = useState(searchParams.get('minQuantity') || '');
  const [pricingType, setPricingType] = useState(searchParams.get('pricingType') || '');
  const [availabilityStatus, setAvailabilityStatus] = useState(searchParams.get('availabilityStatus') || '');
  const [sortBy, setSortBy] = useState(searchParams.get('sortBy') || 'newest');
  const [page, setPage] = useState(Number(searchParams.get('page') || 1));

  const [viewMode, setViewMode] = useState<'grid' | 'table'>('grid');
  const [previewCurrency, setPreviewCurrency] = useState<'ETB' | 'USD' | 'EUR'>('ETB');
  const [compareItems, setCompareItems] = useState<Material[]>([]);
  const [showCompareModal, setShowCompareModal] = useState(false);
  const [showSaveAlertModal, setShowSaveAlertModal] = useState(false);
  const [alertName, setAlertName] = useState('');

  useEffect(() => {
    materialApi.getCategories(true).then(setCategories).catch(() => {});
  }, []);

  const fetchMaterials = async (targetPage = page, overrideCity?: string) => {
    setLoading(true);
    setError(null);
    const activeCity = overrideCity !== undefined ? overrideCity : city;
    try {
      const params: Record<string, unknown> = {
        page: targetPage,
        pageSize: 12,
        sortBy,
      };
      if (search.trim()) params.search = search.trim();
      if (categoryId) params.categoryId = categoryId;
      if (activeCity.trim()) params.city = activeCity.trim();
      if (minPrice) params.minPrice = minPrice;
      if (maxPrice) params.maxPrice = maxPrice;
      if (minQuantity) params.minQuantity = minQuantity;
      if (pricingType) params.pricingType = pricingType;
      if (availabilityStatus) params.availabilityStatus = availabilityStatus;

      const res = await materialApi.search(params);
      setData(res);
    } catch {
      setError('Failed to load recyclable materials. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchMaterials(page);
  }, [page, sortBy, categoryId, pricingType, availabilityStatus]);

  const handleApplyFilters = (e: React.FormEvent) => {
    e.preventDefault();
    setPage(1);
    const next = new URLSearchParams();
    if (search.trim()) next.set('search', search.trim());
    if (categoryId) next.set('categoryId', categoryId);
    if (city.trim()) next.set('city', city.trim());
    setSearchParams(next);
    fetchMaterials(1);
  };

  const handleQuickCity = (targetCity: string) => {
    const nextCity = city === targetCity ? '' : targetCity;
    setCity(nextCity);
    setPage(1);
    fetchMaterials(1, nextCity);
  };

  const resetFilters = () => {
    setSearch('');
    setCategoryId('');
    setCity('');
    setMinPrice('');
    setMaxPrice('');
    setMinQuantity('');
    setPricingType('');
    setAvailabilityStatus('');
    setSortBy('newest');
    setPage(1);
    setSearchParams({});
    fetchMaterials(1, '');
  };

  const toggleCompare = (m: Material) => {
    setCompareItems((prev) => {
      if (prev.some((x) => x.id === m.id)) {
        return prev.filter((x) => x.id !== m.id);
      }
      if (prev.length >= 3) {
        showToast('You can compare up to 3 materials side by side.', 'info');
        return prev;
      }
      return [...prev, m];
    });
  };

  const formatPreviewPrice = (m: Material) => {
    if (m.pricingType === 'FREE') return 'Free / Donation';
    const base = `${Number(m.expectedPrice).toLocaleString()} ${m.currency}`;
    if (previewCurrency === 'ETB') return base;
    const rate = FX_RATES[previewCurrency];
    const converted = (Number(m.expectedPrice) * rate.factor).toFixed(2);
    return `${base} (≈ ${converted} ${previewCurrency})`;
  };

  const handleSaveAlert = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!alertName.trim()) return;
    try {
      await ecosystemApi.createSavedSearch({
        name: alertName.trim(),
        keyword: search.trim() || null,
        categoryId: categoryId ? Number(categoryId) : null,
        city: city.trim() || null,
        minQuantity: minQuantity ? Number(minQuantity) : null,
        maxPrice: maxPrice ? Number(maxPrice) : null,
      });
      showToast('Search alert saved! View it in your Watchlist & Alerts workspace.', 'success');
      setShowSaveAlertModal(false);
      setAlertName('');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <main className="flex-1 mx-auto w-full max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="mb-5 flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Browse Recyclable Materials</h1>
            <p className="text-sm text-slate-600">Search, compare, and set smart supply alerts across verified listings.</p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {user ? (
              <button
                type="button"
                onClick={() => {
                  setAlertName(
                    [search.trim(), city.trim()].filter(Boolean).join(' in ') || 'My Supply Alert'
                  );
                  setShowSaveAlertModal(true);
                }}
                className="btn-secondary py-2 px-3 text-xs"
              >
                <BellPlus className="h-3.5 w-3.5 text-forest-700" /> Save Search Alert
              </button>
            ) : (
              <Link to="/login" className="btn-secondary py-2 px-3 text-xs">
                <BellPlus className="h-3.5 w-3.5" /> Sign in for Alerts
              </Link>
            )}

            <select
              aria-label="Preview Currency"
              value={previewCurrency}
              onChange={(e) => setPreviewCurrency(e.target.value as 'ETB' | 'USD' | 'EUR')}
              className="input-field py-2 text-xs w-32"
            >
              <option value="ETB">Currency: ETB</option>
              <option value="USD">Preview: USD</option>
              <option value="EUR">Preview: EUR</option>
            </select>

            <div className="inline-flex rounded-xl border border-slate-200 bg-white p-0.5">
              <button
                type="button"
                onClick={() => setViewMode('grid')}
                className={`p-1.5 rounded-lg text-xs flex items-center gap-1 ${viewMode === 'grid' ? 'bg-forest-700 text-white' : 'text-slate-600 hover:bg-slate-100'}`}
                aria-label="Grid View"
              >
                <LayoutGrid className="h-3.5 w-3.5" />
              </button>
              <button
                type="button"
                onClick={() => setViewMode('table')}
                className={`p-1.5 rounded-lg text-xs flex items-center gap-1 ${viewMode === 'table' ? 'bg-forest-700 text-white' : 'text-slate-600 hover:bg-slate-100'}`}
                aria-label="Table View"
              >
                <List className="h-3.5 w-3.5" />
              </button>
            </div>

            <div className="flex items-center gap-1.5">
              <label htmlFor="sortBy" className="text-xs font-medium text-slate-600">Sort:</label>
              <select
                id="sortBy"
                value={sortBy}
                onChange={(e) => { setSortBy(e.target.value); setPage(1); }}
                className="input-field py-2 text-sm w-44"
              >
                <option value="newest">Newest First</option>
                <option value="price_asc">Price: Low to High</option>
                <option value="price_desc">Price: High to Low</option>
                <option value="quantity_desc">Largest Quantity</option>
              </select>
            </div>
          </div>
        </div>

        {/* City Quick Filter Pills */}
        <div className="mb-4 flex flex-wrap items-center gap-2">
          <span className="text-xs font-semibold text-slate-500 flex items-center gap-1">
            <MapPin className="h-3.5 w-3.5 text-forest-700" /> Quick Hubs:
          </span>
          {QUICK_CITIES.map((c) => {
            const active = city.toLowerCase() === c.toLowerCase();
            return (
              <button
                key={c}
                type="button"
                onClick={() => handleQuickCity(c)}
                className={`rounded-full px-3 py-1 text-xs font-medium transition-colors ${
                  active
                    ? 'bg-forest-700 text-white shadow-sm'
                    : 'bg-white border border-slate-200 text-slate-600 hover:border-forest-300 hover:text-forest-800'
                }`}
              >
                {c}
              </button>
            );
          })}
        </div>

        {/* Filter Bar */}
        <form onSubmit={handleApplyFilters} className="glass-panel p-5 mb-7 space-y-4">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <div className="relative">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
              <input
                type="text"
                placeholder="Keyword (PET, copper, carton...)"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                className="input-field pl-9"
              />
            </div>

            <select
              value={categoryId}
              onChange={(e) => { setCategoryId(e.target.value); setPage(1); }}
              className="input-field"
              aria-label="Category"
            >
              <option value="">All Categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>

            <input
              type="text"
              placeholder="City / Location (e.g. Addis Ababa)"
              value={city}
              onChange={(e) => setCity(e.target.value)}
              className="input-field"
            />

            <select
              value={pricingType}
              onChange={(e) => { setPricingType(e.target.value); setPage(1); }}
              className="input-field"
              aria-label="Pricing Type"
            >
              <option value="">All Pricing Types</option>
              <option value="FIXED_PRICE">Fixed Price</option>
              <option value="NEGOTIABLE">Negotiable</option>
              <option value="FREE">Free / Donation</option>
            </select>
          </div>

          <div className="grid grid-cols-2 gap-3 sm:grid-cols-5 items-center">
            <input
              type="number"
              min="0"
              placeholder="Min Price (ETB)"
              value={minPrice}
              onChange={(e) => setMinPrice(e.target.value)}
              className="input-field"
            />
            <input
              type="number"
              min="0"
              placeholder="Max Price (ETB)"
              value={maxPrice}
              onChange={(e) => setMaxPrice(e.target.value)}
              className="input-field"
            />
            <input
              type="number"
              min="0"
              placeholder="Min Quantity"
              value={minQuantity}
              onChange={(e) => setMinQuantity(e.target.value)}
              className="input-field"
            />
            <select
              value={availabilityStatus}
              onChange={(e) => { setAvailabilityStatus(e.target.value); setPage(1); }}
              className="input-field"
              aria-label="Availability"
            >
              <option value="">Any Availability</option>
              <option value="AVAILABLE">Available</option>
              <option value="PARTIALLY_RESERVED">Partially Reserved</option>
            </select>
            <div className="flex gap-2">
              <button type="submit" className="btn-primary flex-1 py-2.5">
                <Filter className="h-4 w-4" /> Filter
              </button>
              <button type="button" onClick={resetFilters} className="btn-secondary px-3 py-2.5" aria-label="Reset filters">
                <X className="h-4 w-4" />
              </button>
            </div>
          </div>
        </form>

        {loading ? (
          <LoadingSpinner label="Searching recyclable materials..." />
        ) : error ? (
          <ErrorState message={error} onRetry={() => fetchMaterials(page)} />
        ) : !data || data.items.length === 0 ? (
          <EmptyState
            title="No matching materials found"
            description="Try adjusting your search keywords, category, or city filters."
            action={<button onClick={resetFilters} className="btn-secondary">Clear All Filters</button>}
          />
        ) : viewMode === 'grid' ? (
          <>
            <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3 mb-8">
              {data.items.map((m) => {
                const selected = compareItems.some((x) => x.id === m.id);
                return (
                  <div key={m.id} className="flex flex-col">
                    <MaterialCard material={m} />
                    <div className="mt-1.5 flex items-center justify-between px-1 text-xs text-slate-500">
                      <span>{previewCurrency !== 'ETB' ? formatPreviewPrice(m) : m.condition.replace(/_/g, ' ')}</span>
                      <button
                        type="button"
                        onClick={() => toggleCompare(m)}
                        className={`inline-flex items-center gap-1 rounded-md px-2 py-1 font-medium transition-colors ${
                          selected
                            ? 'bg-forest-700 text-white'
                            : 'hover:bg-slate-200/70 text-slate-600'
                        }`}
                      >
                        <GitCompare className="h-3 w-3" /> {selected ? 'Comparing' : 'Compare'}
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={(p) => setPage(p)} />
          </>
        ) : (
          <>
            <div className="card overflow-hidden mb-8">
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="bg-slate-50 border-b border-slate-200 text-xs font-semibold uppercase text-slate-500">
                    <tr>
                      <th className="px-4 py-3">Material</th>
                      <th className="px-4 py-3">Category</th>
                      <th className="px-4 py-3">Available</th>
                      <th className="px-4 py-3">Price ({previewCurrency})</th>
                      <th className="px-4 py-3">City</th>
                      <th className="px-4 py-3">Status</th>
                      <th className="px-4 py-3 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-200">
                    {data.items.map((m) => {
                      const selected = compareItems.some((x) => x.id === m.id);
                      return (
                        <tr key={m.id} className="hover:bg-slate-50/70">
                          <td className="px-4 py-3">
                            <Link to={`/materials/${m.id}`} className="font-semibold text-slate-900 hover:text-forest-700">
                              {m.title}
                            </Link>
                            <div className="text-xs text-slate-500">{m.quality} &bull; {m.condition}</div>
                          </td>
                          <td className="px-4 py-3 text-slate-600">{m.categoryName}</td>
                          <td className="px-4 py-3 font-medium">{m.availableQuantity} {m.unit}</td>
                          <td className="px-4 py-3 text-forest-800 font-semibold">{formatPreviewPrice(m)}</td>
                          <td className="px-4 py-3 text-slate-600">{m.city}</td>
                          <td className="px-4 py-3"><StatusBadge status={m.availabilityStatus} /></td>
                          <td className="px-4 py-3 text-right space-x-2 whitespace-nowrap">
                            <button
                              type="button"
                              onClick={() => toggleCompare(m)}
                              className={`px-2.5 py-1 rounded-lg text-xs font-medium border ${
                                selected
                                  ? 'bg-forest-700 text-white border-forest-700'
                                  : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'
                              }`}
                            >
                              {selected ? 'Selected' : 'Compare'}
                            </button>
                            <Link to={`/materials/${m.id}`} className="btn-primary px-2.5 py-1 text-xs">
                              View
                            </Link>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </div>
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={(p) => setPage(p)} />
          </>
        )}
      </main>

      {/* Floating Compare Drawer Bar */}
      {compareItems.length > 0 && (
        <div className="fixed bottom-4 left-1/2 -translate-x-1/2 z-40 rounded-2xl bg-slate-900 text-white px-5 py-3 shadow-2xl flex items-center gap-4 border border-slate-700">
          <div className="text-xs">
            <strong>{compareItems.length}</strong> / 3 materials selected to compare
          </div>
          <button
            type="button"
            onClick={() => setShowCompareModal(true)}
            className="rounded-lg bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-semibold px-3 py-1.5 text-xs flex items-center gap-1"
          >
            <GitCompare className="h-3.5 w-3.5" /> Compare Side-by-Side
          </button>
          <button
            type="button"
            onClick={() => setCompareItems([])}
            className="text-xs text-slate-300 hover:text-white"
          >
            Clear
          </button>
        </div>
      )}

      {/* Compare Modal */}
      <Modal open={showCompareModal} onClose={() => setShowCompareModal(false)} title="Material Side-by-Side Comparison">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs border-collapse">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50">
                <th className="p-2.5 font-semibold text-slate-600">Attribute</th>
                {compareItems.map((m) => (
                  <th key={m.id} className="p-2.5 font-bold text-slate-900">
                    <Link to={`/materials/${m.id}`} onClick={() => setShowCompareModal(false)} className="hover:text-forest-700">
                      {m.title}
                    </Link>
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              <tr>
                <td className="p-2.5 font-medium text-slate-500">Category</td>
                {compareItems.map((m) => <td key={m.id} className="p-2.5">{m.categoryName}</td>)}
              </tr>
              <tr>
                <td className="p-2.5 font-medium text-slate-500">Available Qty</td>
                {compareItems.map((m) => <td key={m.id} className="p-2.5 font-semibold">{m.availableQuantity} {m.unit}</td>)}
              </tr>
              <tr>
                <td className="p-2.5 font-medium text-slate-500">Price ({previewCurrency})</td>
                {compareItems.map((m) => <td key={m.id} className="p-2.5 text-forest-700 font-semibold">{formatPreviewPrice(m)}</td>)}
              </tr>
              <tr>
                <td className="p-2.5 font-medium text-slate-500">Quality &amp; Condition</td>
                {compareItems.map((m) => <td key={m.id} className="p-2.5">{m.quality} / {m.condition}</td>)}
              </tr>
              <tr>
                <td className="p-2.5 font-medium text-slate-500">City</td>
                {compareItems.map((m) => <td key={m.id} className="p-2.5">{m.city}</td>)}
              </tr>
              <tr>
                <td className="p-2.5 font-medium text-slate-500">Owner</td>
                {compareItems.map((m) => <td key={m.id} className="p-2.5">{m.ownerName}</td>)}
              </tr>
            </tbody>
          </table>
        </div>
      </Modal>

      {/* Save Search Alert Modal */}
      <Modal open={showSaveAlertModal} onClose={() => setShowSaveAlertModal(false)} title="Save Search Alert">
        <form onSubmit={handleSaveAlert} className="space-y-4">
          <p className="text-xs text-slate-600">
            Save your current keyword, category, hub city, and quantity/price thresholds to get matched quickly in your Watchlist &amp; Alerts workspace.
          </p>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Alert Name</label>
            <input
              type="text"
              required
              value={alertName}
              onChange={(e) => setAlertName(e.target.value)}
              className="input-field"
              placeholder="e.g. Addis PET Grade A Supply"
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setShowSaveAlertModal(false)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Save Alert</button>
          </div>
        </form>
      </Modal>

      <Footer />
    </div>
  );
};
