import React from 'react';
import { Link } from 'react-router-dom';
import { MapPin, Package, Scale } from 'lucide-react';
import type { Material } from '../../types';
import { resolveFileUrl } from '../../api/client';
import { StatusBadge } from '../common/UI';

export const MaterialCard: React.FC<{ material: Material }> = ({ material }) => {
  const primaryImage = material.images?.find((i) => i.primary) || material.images?.[0];

  return (
    <Link
      to={`/materials/${material.id}`}
      className="card group flex flex-col overflow-hidden transition hover:border-forest-300 hover:shadow-md"
    >
      <div className="relative h-44 w-full bg-forest-50 overflow-hidden">
        {primaryImage ? (
          <img
            src={resolveFileUrl(primaryImage.url)}
            alt={material.title}
            className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
          />
        ) : (
          <div className="flex h-full w-full flex-col items-center justify-center text-forest-600/70">
            <Package className="h-10 w-10 mb-1" />
            <span className="text-xs font-medium">{material.categoryName}</span>
          </div>
        )}
        <div className="absolute left-3 top-3">
          <span className="rounded-full bg-white/95 px-2.5 py-1 text-xs font-semibold text-forest-800 shadow-sm">
            {material.categoryName}
          </span>
        </div>
        <div className="absolute right-3 top-3">
          <StatusBadge status={material.availabilityStatus} />
        </div>
      </div>

      <div className="flex flex-1 flex-col p-4">
        <h3 className="line-clamp-1 text-base font-semibold text-slate-900 group-hover:text-forest-700">
          {material.title}
        </h3>
        <p className="mt-1 line-clamp-2 text-xs text-slate-500 flex-1">{material.description}</p>

        <div className="mt-4 space-y-1.5 border-t border-slate-100 pt-3 text-xs text-slate-600">
          <div className="flex items-center justify-between">
            <span className="flex items-center gap-1.5">
              <Scale className="h-3.5 w-3.5 text-forest-600" />
              Available: <strong className="text-slate-900">{material.availableQuantity} {material.unit}</strong>
            </span>
            <span className="font-semibold text-forest-700">
              {material.pricingType === 'FREE'
                ? 'Free / Donation'
                : `${Number(material.expectedPrice).toLocaleString()} ${material.currency}`}
            </span>
          </div>
          <div className="flex items-center justify-between text-slate-500">
            <span className="flex items-center gap-1">
              <MapPin className="h-3.5 w-3.5" /> {material.city}
            </span>
            <span>{material.quality.replace(/_/g, ' ')}</span>
          </div>
        </div>
      </div>
    </Link>
  );
};
