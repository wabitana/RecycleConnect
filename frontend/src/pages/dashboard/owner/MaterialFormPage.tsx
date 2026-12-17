import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Trash2, Upload } from 'lucide-react';
import { materialApi } from '../../../api/services';
import { extractApiError, resolveFileUrl } from '../../../api/client';
import { useToast } from '../../../context/ToastContext';
import type { MaterialCategory, MaterialImage } from '../../../types';
import { DashboardLayout } from '../../../components/layout/DashboardLayout';
import { LoadingSpinner } from '../../../components/common/UI';

const materialSchema = z.object({
  categoryId: z.coerce.number().min(1, 'Category is required'),
  title: z.string().min(3, 'Title must be at least 3 characters').max(200),
  description: z.string().min(10, 'Description must be at least 10 characters'),
  quantity: z.coerce.number().positive('Quantity must be greater than zero'),
  unit: z.string().min(1, 'Measurement unit is required'),
  quality: z.enum(['HIGH', 'MEDIUM', 'LOW', 'INDUSTRIAL_GRADE', 'MIXED']),
  condition: z.enum(['CLEAN', 'SORTED', 'UNSORTED', 'BALED', 'SHREDDED', 'RAW', 'DAMAGED']),
  pricingType: z.enum(['FIXED_PRICE', 'NEGOTIABLE', 'FREE']),
  expectedPrice: z.coerce.number().min(0, 'Price cannot be negative'),
  currency: z.string().min(3).max(10),
  city: z.string().min(2, 'City is required'),
  region: z.string().optional(),
  addressDetails: z.string().optional(),
  collectionInstructions: z.string().optional(),
});

type MaterialFormValues = z.infer<typeof materialSchema>;

export const MaterialFormPage: React.FC = () => {
  const { id } = useParams();
  const isEdit = !!id;
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [categories, setCategories] = useState<MaterialCategory[]>([]);
  const [existingImages, setExistingImages] = useState<MaterialImage[]>([]);
  const [selectedFiles, setSelectedFiles] = useState<File[]>([]);
  const [previews, setPreviews] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);

  const {
    register,
    watch,
    reset,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<MaterialFormValues>({
    resolver: zodResolver(materialSchema),
    defaultValues: {
      quality: 'MEDIUM',
      condition: 'SORTED',
      pricingType: 'FIXED_PRICE',
      expectedPrice: 0,
      currency: 'ETB',
      unit: 'kg',
    },
  });

  const pricingType = watch('pricingType');

  useEffect(() => {
    const load = async () => {
      try {
        const cats = await materialApi.getCategories(true);
        setCategories(cats);
        if (isEdit) {
          const mat = await materialApi.getById(Number(id));
          setExistingImages(mat.images || []);
          reset({
            categoryId: mat.categoryId,
            title: mat.title,
            description: mat.description,
            quantity: mat.quantity,
            unit: mat.unit,
            quality: mat.quality,
            condition: mat.condition,
            pricingType: mat.pricingType,
            expectedPrice: mat.expectedPrice,
            currency: mat.currency,
            city: mat.city,
            region: mat.region || '',
            addressDetails: mat.addressDetails || '',
            collectionInstructions: mat.collectionInstructions || '',
          });
        } else if (cats.length > 0) {
          reset((prev) => ({ ...prev, categoryId: cats[0].id }));
        }
      } catch (err) {
        showToast(extractApiError(err).message, 'error');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [id]);

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    setSelectedFiles(files);
    setPreviews(files.map((f) => URL.createObjectURL(f)));
  };

  const handleDeleteExistingImage = async (imageId: number) => {
    if (!id) return;
    try {
      await materialApi.deleteImage(Number(id), imageId);
      setExistingImages((prev) => prev.filter((img) => img.id !== imageId));
      showToast('Image deleted', 'success');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const onSubmit = async (values: MaterialFormValues) => {
    try {
      const payload = {
        ...values,
        expectedPrice: values.pricingType === 'FREE' ? 0 : values.expectedPrice,
        country: 'Ethiopia',
      };
      const saved = isEdit
        ? await materialApi.update(Number(id), payload)
        : await materialApi.create(payload);

      if (selectedFiles.length > 0) {
        await materialApi.uploadImages(saved.id, selectedFiles);
      }
      showToast(isEdit ? 'Material listing updated' : 'Material listing published', 'success');
      navigate('/dashboard/owner/materials');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">{isEdit ? 'Edit Material Listing' : 'Add Recyclable Material'}</h1>
          <p className="text-sm text-slate-500">Provide accurate quantities, condition, pricing, and collection requirements.</p>
        </div>

        {loading ? (
          <LoadingSpinner />
        ) : (
          <form onSubmit={handleSubmit(onSubmit)} className="card p-6 space-y-5">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div className="sm:col-span-2">
                <label className="block text-xs font-semibold text-slate-700 mb-1">Material Title</label>
                <input type="text" {...register('title')} className="input-field" placeholder="e.g. Clean Clear PET Plastic Bottles" />
                {errors.title && <p className="mt-1 text-xs text-red-600">{errors.title.message}</p>}
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Category</label>
                <select {...register('categoryId')} className="input-field">
                  {categories.map((c) => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
                </select>
                {errors.categoryId && <p className="mt-1 text-xs text-red-600">{errors.categoryId.message}</p>}
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Quantity</label>
                  <input type="number" step="0.01" {...register('quantity')} className="input-field" />
                  {errors.quantity && <p className="mt-1 text-xs text-red-600">{errors.quantity.message}</p>}
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Unit</label>
                  <select {...register('unit')} className="input-field">
                    <option value="kg">kg</option>
                    <option value="ton">ton</option>
                    <option value="bales">bales</option>
                    <option value="pieces">pieces</option>
                    <option value="bags">bags</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Quality</label>
                <select {...register('quality')} className="input-field">
                  <option value="HIGH">High</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="LOW">Low</option>
                  <option value="INDUSTRIAL_GRADE">Industrial Grade</option>
                  <option value="MIXED">Mixed</option>
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Condition</label>
                <select {...register('condition')} className="input-field">
                  <option value="CLEAN">Clean</option>
                  <option value="SORTED">Sorted</option>
                  <option value="UNSORTED">Unsorted</option>
                  <option value="BALED">Baled</option>
                  <option value="SHREDDED">Shredded</option>
                  <option value="RAW">Raw</option>
                  <option value="DAMAGED">Damaged</option>
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Pricing Type</label>
                <select {...register('pricingType')} className="input-field">
                  <option value="FIXED_PRICE">Fixed Price</option>
                  <option value="NEGOTIABLE">Negotiable</option>
                  <option value="FREE">Free / Donation</option>
                </select>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Expected Price</label>
                  <input
                    type="number"
                    step="0.01"
                    disabled={pricingType === 'FREE'}
                    {...register('expectedPrice')}
                    className="input-field disabled:bg-slate-100"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Currency</label>
                  <select {...register('currency')} className="input-field">
                    <option value="ETB">ETB</option>
                    <option value="USD">USD</option>
                    <option value="EUR">EUR</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">City</label>
                <input type="text" {...register('city')} className="input-field" placeholder="Addis Ababa" />
                {errors.city && <p className="mt-1 text-xs text-red-600">{errors.city.message}</p>}
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Region / Sub-City</label>
                <input type="text" {...register('region')} className="input-field" placeholder="Bole Sub-City" />
              </div>

              <div className="sm:col-span-2">
                <label className="block text-xs font-semibold text-slate-700 mb-1">Description</label>
                <textarea rows={4} {...register('description')} className="input-field" />
                {errors.description && <p className="mt-1 text-xs text-red-600">{errors.description.message}</p>}
              </div>

              <div className="sm:col-span-2">
                <label className="block text-xs font-semibold text-slate-700 mb-1">Collection Requirements / Instructions</label>
                <textarea rows={2} {...register('collectionInstructions')} className="input-field" placeholder="Loading hours, vehicle access, weighing rules..." />
              </div>

              <div className="sm:col-span-2">
                <label className="block text-xs font-semibold text-slate-700 mb-2">Material Images (JPEG, PNG, WebP)</label>
                <label className="flex cursor-pointer items-center justify-center gap-2 rounded-lg border-2 border-dashed border-slate-300 bg-slate-50 px-4 py-6 text-sm font-medium text-slate-600 hover:border-forest-500">
                  <Upload className="h-5 w-5 text-forest-700" />
                  <span>Select multiple images to upload</span>
                  <input type="file" multiple accept="image/png,image/jpeg,image/webp" onChange={handleFileChange} className="hidden" />
                </label>

                {(existingImages.length > 0 || previews.length > 0) && (
                  <div className="mt-3 flex flex-wrap gap-3">
                    {existingImages.map((img) => (
                      <div key={img.id} className="relative h-24 w-24 rounded-lg overflow-hidden border border-slate-200">
                        <img src={resolveFileUrl(img.url)} alt="" className="h-full w-full object-cover" />
                        <button
                          type="button"
                          onClick={() => handleDeleteExistingImage(img.id)}
                          className="absolute right-1 top-1 rounded bg-red-600 p-1 text-white"
                          aria-label="Delete image"
                        >
                          <Trash2 className="h-3 w-3" />
                        </button>
                      </div>
                    ))}
                    {previews.map((src, i) => (
                      <div key={i} className="h-24 w-24 rounded-lg overflow-hidden border border-forest-300">
                        <img src={src} alt="" className="h-full w-full object-cover" />
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>

            <div className="flex justify-end gap-3 pt-2">
              <button type="button" onClick={() => navigate('/dashboard/owner/materials')} className="btn-secondary">
                Cancel
              </button>
              <button type="submit" disabled={isSubmitting} className="btn-primary">
                {isSubmitting ? 'Saving...' : isEdit ? 'Update Listing' : 'Publish Material'}
              </button>
            </div>
          </form>
        )}
      </div>
    </DashboardLayout>
  );
};
