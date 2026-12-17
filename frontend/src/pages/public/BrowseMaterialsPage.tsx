import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Filter, Search, X } from 'lucide-react';
import { materialApi } from '../../api/services';
import type { Material, MaterialCategory, PagedResponse } from '../../types';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { MaterialCard } from '../../components/materials/MaterialCard';
import { EmptyState, ErrorState, LoadingSpinner, Pagination } from '../../components/common/UI';

export const BrowseMaterialsPage: React.FC = () => {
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

  useEffect(() => {
    materialApi.getCategories(true).then(setCategories).catch(() => {});
  }, []);

  const fetchMaterials = async (targetPage = page) => {
    setLoading(true);
    setError(null);
    try {
      const params: Record<string, unknown> = {
        page: targetPage,
        pageSize: 12,
        sortBy,
      };
      if (search.trim()) params.search = search.trim();
      if (categoryId) params.categoryId = categoryId;
      if (city.trim()) params.city = city.trim();
      if (minPrice) params.minPrice = minPrice;
      if (maxPrice) params.maxPrice = maxPrice;
      if (minQuantity) params.minQuantity = minQuantity;
      if (pricingType) params.pricingType = pricingType;
      if (availabilityStatus) params.availabilityStatus = availabilityStatus;

      const res = await materialApi.search(params);
      setData(res);
    } catch (err) {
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
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <main className="flex-1 mx-auto w-full max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="mb-6 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Browse Recyclable Materials</h1>
            <p className="text-sm text-slate-600">Search and filter verified listings across Ethiopia.</p>
          </div>
          <div className="flex items-center gap-2">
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
        ) : (
          <>
            <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3 mb-8">
              {data.items.map((m) => (
                <MaterialCard key={m.id} material={m} />
              ))}
            </div>
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={(p) => setPage(p)} />
          </>
        )}
      </main>
      <Footer />
    </div>
  );
};
