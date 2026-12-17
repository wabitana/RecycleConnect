import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowUpRight, MapPin, Package, Scale } from 'lucide-react';
import type { Material } from '../../types';
import { resolveFileUrl } from '../../api/client';
import { StatusBadge } from '../common/UI';

export const MaterialCard: React.FC<{ material: Material }> = ({ material }) => {
  const primaryImage = material.images?.find((i) => i.primary) || material.images?.[0];

  return (
    <Link
      to={`/materials/${material.id}`}
      className="card-interactive group flex flex-col overflow-hidden"
    >
      <div className="relative h-48 w-full bg-gradient-to-br from-forest-50 via-emerald-50/70 to-slate-100 overflow-hidden">
        {primaryImage ? (
          <img
            src={resolveFileUrl(primaryImage.url)}
            alt={material.title}
            className="h-full w-full object-cover transition-transform duration-500 ease-out group-hover:scale-105"
          />
        ) : (
          <div className="bg-dot-matrix flex h-full w-full flex-col items-center justify-center text-forest-700/75">
            <div className="rounded-2xl bg-white/80 p-3 shadow-sm backdrop-blur transition-transform duration-300 group-hover:scale-110">
              <Package className="h-8 w-8 text-forest-700" />
            </div>
            <span className="mt-2 text-xs font-semibold tracking-wide text-forest-800">{material.categoryName}</span>
          </div>
        )}
        <div className="pointer-events-none absolute inset-x-0 bottom-0 h-14 bg-gradient-to-t from-black/20 to-transparent opacity-0 transition-opacity duration-300 group-hover:opacity-100" />
        <div className="absolute left-3 top-3">
          <span className="rounded-full border border-white/70 bg-white/90 px-2.5 py-1 text-xs font-semibold text-forest-800 shadow-sm backdrop-blur">
            {material.categoryName}
          </span>
        </div>
        <div className="absolute right-3 top-3">
          <StatusBadge status={material.availabilityStatus} />
        </div>
      </div>

      <div className="flex flex-1 flex-col p-5">
        <div className="flex items-start justify-between gap-2">
          <h3 className="line-clamp-1 font-display text-base font-bold text-slate-900 transition-colors group-hover:text-forest-700">
            {material.title}
          </h3>
          <ArrowUpRight className="h-4 w-4 shrink-0 text-slate-300 transition-all duration-200 group-hover:translate-x-0.5 group-hover:-translate-y-0.5 group-hover:text-forest-600" />
        </div>
        <p className="mt-1.5 line-clamp-2 text-xs leading-relaxed text-slate-500 flex-1">{material.description}</p>

        <div className="mt-4 space-y-2 border-t border-slate-100 pt-3.5 text-xs text-slate-600">
          <div className="flex items-center justify-between">
            <span className="flex items-center gap-1.5">
              <Scale className="h-3.5 w-3.5 text-forest-600" />
              Available: <strong className="text-slate-900">{material.availableQuantity} {material.unit}</strong>
            </span>
            <span className="rounded-md bg-forest-50 px-2 py-0.5 font-semibold text-forest-700">
              {material.pricingType === 'FREE'
                ? 'Free / Donation'
                : `${Number(material.expectedPrice).toLocaleString()} ${material.currency}`}
            </span>
          </div>
          <div className="flex items-center justify-between text-slate-500">
            <span className="flex items-center gap-1">
              <MapPin className="h-3.5 w-3.5 text-emerald-600" /> {material.city}
            </span>
            <span className="font-medium">{material.quality.replace(/_/g, ' ')}</span>
          </div>
        </div>
      </div>
    </Link>
  );
};
