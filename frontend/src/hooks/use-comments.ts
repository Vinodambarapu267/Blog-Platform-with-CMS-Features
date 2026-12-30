import { useMemo } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { commentsApi } from "@/api/comments";
import { postsApi } from "@/api/posts";
import { postKeys } from "@/hooks/use-posts";
import { useCurrentUser } from "@/hooks/use-users";
import type { Comment, CommentDto, CommentStatus } from "@/types";

export const commentKeys = {
  forPost: (postId: number) => ["comments", postId] as const,
  byAuthor: (authorId: number) => ["comments", "author", authorId] as const,
  all: () => ["comments", "all"] as const,
};

export function useComments(postId: number, enabled = true) {
  return useQuery({
    queryKey: commentKeys.forPost(postId),
    queryFn: () => commentsApi.listForPost(postId),
    enabled: enabled && Number.isFinite(postId),
   
  });
}

export function useAllComments(enabled = true) {
  return useQuery({
    queryKey: commentKeys.all(),
    queryFn: () => commentsApi.listAll(),
    enabled,
  });
}

export function useMyComments(enabled = true) {
  const currentUser = useCurrentUser();
  const userId = currentUser.data?.userId;

  const postsQuery = useQuery({
    queryKey: postKeys.allPosts,
    queryFn: () => postsApi.listAll(),
    enabled,
    staleTime: 60_000,
  });

  const commentsQuery = useQuery({
    queryKey: commentKeys.byAuthor(userId ?? -1),
    queryFn: () => commentsApi.listByAuthor(userId as number),
    enabled: enabled && Number.isFinite(userId),
    staleTime: 30_000,
  });

  const postTitleById = useMemo(
    () => new Map((postsQuery.data ?? []).map((p) => [p.postId, p.title])),
    [postsQuery.data]
  );

  const isLoading = currentUser.isLoading || (enabled && (commentsQuery.isLoading || postsQuery.isLoading));
  const isError = currentUser.isError || commentsQuery.isError;
  const firstError = currentUser.error ?? commentsQuery.error;

  const refetch = () => {
    postsQuery.refetch();
    commentsQuery.refetch();
  };

  return {
    data: commentsQuery.data ?? [],
    isLoading,
    isError,
    error: firstError,
    refetch,
    postTitleById,
  };
}

export function useCreateComment(postId: number) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CommentDto) => commentsApi.create(postId, payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: commentKeys.forPost(postId) });
      qc.invalidateQueries({ queryKey: ["comments", "author"] });
      qc.invalidateQueries({ queryKey: commentKeys.all() });
      toast.success("Comment posted");
    },
    onError: (err: Error) => toast.error(err.message),
  });
}

export function useModerateComment() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, status }: { id: number; status: Exclude<CommentStatus, "DELETED"> }) =>
      commentsApi.updateStatus(id, status),
   onMutate: async ({ id, status }) => {
      await qc.cancelQueries({ queryKey: ["comments"] });
      const previous = qc.getQueriesData<Comment[]>({ queryKey: ["comments"] });
      qc.setQueriesData<Comment[]>({ queryKey: ["comments"] }, (old) =>
        old?.map((c) => (c.commentId === id ? { ...c, status } : c))
      );
      return { previous };
    },
    onError: (err: Error, _vars, context) => {
      context?.previous.forEach(([key, data]) => qc.setQueryData(key, data));
      toast.error(err.message);
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["comments"] });
      toast.success("Comment moderated");
    },
  });
}

export function useDeleteComment() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => commentsApi.remove(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["comments"] });
      toast.success("Comment deleted");
    },
    onError: (err: Error) => toast.error(err.message),
  });
}